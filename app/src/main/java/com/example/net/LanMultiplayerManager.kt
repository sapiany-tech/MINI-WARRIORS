package com.example.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import com.example.data.model.GameMode
import com.example.engine.RemotePlayerSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

data class LobbyPlayer(
    val id: String,
    val nickname: String,
    val heroId: String,
    val skinId: String,
    val team: Int,
    val isHost: Boolean,
    val ready: Boolean = true,
    val badgeSymbol: String = "⭐",
    val badgeColorHex: Long = 0xFF38BDF8
)

data class DiscoveredRoom(
    val hostIp: String,
    val port: Int,
    val hostName: String,
    val hostBadgeSymbol: String = "👑",
    val hostBadgeColorHex: Long = 0xFFFFB703,
    val worldId: String = "green_valley",
    val mode: GameMode = GameMode.ADVENTURE_COOP,
    val playerCount: Int = 1,
    val maxPlayers: Int = 8,
    val lastSeenMs: Long = System.currentTimeMillis()
)

enum class LanRole { NONE, HOST, CLIENT }

data class LanState(
    val role: LanRole = LanRole.NONE,
    val connected: Boolean = false,
    val localIp: String = "192.168.43.1",
    val hostIp: String = "",
    val suggestedHostIp: String = "",
    val tcpPort: Int = LanMultiplayerManager.DEFAULT_TCP_PORT,
    val udpPort: Int = LanMultiplayerManager.DEFAULT_UDP_PORT,
    val maxPlayers: Int = 8,
    val selectedWorldId: String = "green_valley",
    val selectedMode: GameMode = GameMode.ADVENTURE_COOP,
    val sharedSeed: Long = 1001L,
    val matchStarted: Boolean = false,
    val players: List<LobbyPlayer> = emptyList(),
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val isScanning: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val lastEmote: Pair<String, String>? = null, // senderNickname to phrase
    val lastPlayerJoinTick: Long = 0L
)

class LanMultiplayerManager(
    private val context: Context? = null
) {
    companion object {
        const val DEFAULT_TCP_PORT = 24860
        const val DEFAULT_UDP_PORT = 24861
        const val DISCOVERY_PORT = 24862
        const val MAX_PLAYERS = 8
        const val BEACON_MAGIC = "MINI_WARRIORS_HOST_V2"
        const val PROBE_MAGIC = "MINI_WARRIORS_FIND_V2"
        private const val ROOM_STALE_MS = 6500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(LanState(localIp = detectLocalIp(), suggestedHostIp = detectGatewayIp() ?: ""))
    val state: StateFlow<LanState> = _state.asStateFlow()

    private val _remoteSnapshots = MutableStateFlow<List<RemotePlayerSnapshot>>(emptyList())
    val remoteSnapshots: StateFlow<List<RemotePlayerSnapshot>> = _remoteSnapshots.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var udpSocket: DatagramSocket? = null
    private var discoverySocket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private val clientWriters = ConcurrentHashMap<String, PrintWriter>()
    private val clientAddresses = ConcurrentHashMap<String, InetAddress>()
    private val snapshotsMap = ConcurrentHashMap<String, RemotePlayerSnapshot>()
    private val discoveredMap = ConcurrentHashMap<String, DiscoveredRoom>()
    private val pendingEmotes = ConcurrentHashMap<String, Pair<String, Long>>() // playerId -> (text, expiryMs)

    private var acceptJob: Job? = null
    private var readJob: Job? = null
    private var udpListenJob: Job? = null
    private var beaconJob: Job? = null
    private var discoveryJob: Job? = null
    private var gatewayProbeJob: Job? = null

    val localPlayerId: String = "p_${System.nanoTime().toString(16).takeLast(6)}"

    fun refreshLocalIp() {
        val ip = detectLocalIp()
        val gw = detectGatewayIp() ?: ""
        _state.value = _state.value.copy(localIp = ip, suggestedHostIp = gw)
    }

    private fun acquireMulticastLock() {
        val ctx = context ?: return
        runCatching {
            if (multicastLock == null) {
                val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wm?.createMulticastLock("mini_warriors_lan")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    /**
     * Automatically searches for nearby Hotspot / Wi-Fi game hosts without requiring
     * kids to type any IP address! Uses UDP broadcast listener + broadcast probes +
     * direct Hotspot gateway TCP fallback probe.
     */
    fun startDiscovery(port: Int = DEFAULT_TCP_PORT) {
        if (_state.value.role == LanRole.HOST) return
        stopDiscovery()
        acquireMulticastLock()
        val ip = detectLocalIp()
        val gw = detectGatewayIp() ?: ""
        _state.value = _state.value.copy(
            localIp = ip,
            suggestedHostIp = gw,
            isScanning = true,
            errorMessage = null
        )

        // 1. UDP listener for Host beacons
        discoveryJob = scope.launch {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1200
                    bind(InetSocketAddress(DISCOVERY_PORT))
                }
                discoverySocket = sock
                val buf = ByteArray(1024)
                var lastProbeMs = 0L
                while (isActive && !sock.isClosed && _state.value.role != LanRole.HOST) {
                    val now = System.currentTimeMillis()
                    if (now - lastProbeMs >= 1600L) {
                        lastProbeMs = now
                        sendDiscoveryProbe(sock)
                        pruneStaleRooms(now)
                    }
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        sock.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val o = JSONObject(text)
                        if (o.optString("magic") == BEACON_MAGIC) {
                            val hIp = o.optString("ip").takeIf { it.isNotBlank() && it != "0.0.0.0" }
                                ?: packet.address.hostAddress.orEmpty()
                            if (hIp.isNotBlank() && hIp != _state.value.localIp) {
                                recordDiscoveredRoom(
                                    DiscoveredRoom(
                                        hostIp = hIp,
                                        port = o.optInt("port", port),
                                        hostName = o.optString("host", "Host").take(16),
                                        hostBadgeSymbol = o.optString("bs", "👑"),
                                        hostBadgeColorHex = o.optLong("bc", 0xFFFFB703),
                                        worldId = o.optString("world", "green_valley"),
                                        mode = runCatching { GameMode.valueOf(o.optString("mode")) }.getOrDefault(GameMode.ADVENTURE_COOP),
                                        playerCount = o.optInt("count", 1),
                                        maxPlayers = o.optInt("max", MAX_PLAYERS),
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // Normal loop tick to resend probes & prune stale rooms
                    } catch (_: Exception) {
                        delay(200L)
                    }
                }
            } catch (_: Exception) {
                // UDP port busy — gateway TCP probe still discovers Host reliably!
            }
        }

        // 2. Direct TCP probe of Android Hotspot gateway IP & common hotspot IPs
        gatewayProbeJob = scope.launch {
            while (isActive && _state.value.role != LanRole.HOST && !_state.value.connected) {
                val myIp = detectLocalIp()
                val candidates = linkedSetOf<String>()
                detectGatewayIp()?.let { candidates.add(it) }
                // Infer subnet .1 gateway (e.g. 192.168.43.55 -> 192.168.43.1)
                if (myIp.count { it == '.' } == 3) {
                    val prefix = myIp.substringBeforeLast('.')
                    candidates.add("$prefix.1")
                }
                // Well-known Android / Samsung / iOS / Windows Hotspot host IPs
                candidates.add("192.168.43.1")
                candidates.add("192.168.49.1")
                candidates.add("192.168.137.1")
                candidates.add("172.20.10.1")
                candidates.remove(myIp)

                for (cand in candidates) {
                    if (!isActive || _state.value.role == LanRole.HOST || _state.value.connected) break
                    probeHostViaTcp(cand, port)
                }
                pruneStaleRooms(System.currentTimeMillis())
                delay(2000L)
            }
        }
    }

    private fun probeHostViaTcp(ip: String, port: Int) {
        runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(ip, port), 380)
                sock.soTimeout = 600
                val writer = PrintWriter(sock.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                writer.println(JSONObject().put("type", "info").toString())
                val line = reader.readLine() ?: return
                val o = JSONObject(line)
                if (o.optString("type") == "info_reply") {
                    recordDiscoveredRoom(
                        DiscoveredRoom(
                            hostIp = ip,
                            port = o.optInt("port", port),
                            hostName = o.optString("host", "Host").take(16),
                            hostBadgeSymbol = o.optString("bs", "👑"),
                            hostBadgeColorHex = o.optLong("bc", 0xFFFFB703),
                            worldId = o.optString("world", "green_valley"),
                            mode = runCatching { GameMode.valueOf(o.optString("mode")) }.getOrDefault(GameMode.ADVENTURE_COOP),
                            playerCount = o.optInt("count", 1),
                            maxPlayers = o.optInt("max", MAX_PLAYERS),
                            lastSeenMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    private fun recordDiscoveredRoom(room: DiscoveredRoom) {
        discoveredMap[room.hostIp] = room
        val sorted = discoveredMap.values.sortedByDescending { it.lastSeenMs }
        _state.value = _state.value.copy(
            discoveredRooms = sorted,
            suggestedHostIp = sorted.firstOrNull()?.hostIp ?: _state.value.suggestedHostIp
        )
    }

    private fun pruneStaleRooms(nowMs: Long) {
        val removed = discoveredMap.entries.removeIf { nowMs - it.value.lastSeenMs > ROOM_STALE_MS }
        if (removed) {
            _state.value = _state.value.copy(
                discoveredRooms = discoveredMap.values.sortedByDescending { it.lastSeenMs }
            )
        }
    }

    private fun sendDiscoveryProbe(sock: DatagramSocket) {
        val payload = JSONObject().put("magic", PROBE_MAGIC).toString().toByteArray(Charsets.UTF_8)
        getBroadcastAddresses().forEach { addr ->
            runCatching { sock.send(DatagramPacket(payload, payload.size, addr, DISCOVERY_PORT)) }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        gatewayProbeJob?.cancel()
        discoveryJob = null
        gatewayProbeJob = null
        runCatching { discoverySocket?.close() }
        discoverySocket = null
        if (_state.value.role != LanRole.HOST) {
            releaseMulticastLock()
        }
        _state.value = _state.value.copy(isScanning = false)
    }

    fun hostRoom(
        nickname: String,
        heroId: String,
        skinId: String,
        worldId: String,
        mode: GameMode,
        badgeSymbol: String = "⭐",
        badgeColorHex: Long = 0xFF38BDF8,
        port: Int = DEFAULT_TCP_PORT
    ) {
        leaveRoom()
        acquireMulticastLock()
        val seed = System.currentTimeMillis() and 0xFFFFFL
        val ip = detectLocalIp()
        val hostEntry = LobbyPlayer(
            id = localPlayerId,
            nickname = nickname.trim().take(16).ifBlank { "Host" },
            heroId = heroId,
            skinId = skinId,
            team = 0,
            isHost = true,
            ready = true,
            badgeSymbol = badgeSymbol,
            badgeColorHex = badgeColorHex
        )
        _state.value = LanState(
            role = LanRole.HOST,
            connected = true,
            localIp = ip,
            hostIp = ip,
            suggestedHostIp = ip,
            tcpPort = port,
            udpPort = port + 1,
            selectedWorldId = worldId,
            selectedMode = mode,
            sharedSeed = seed,
            players = listOf(hostEntry),
            statusMessage = "Room ready on $ip"
        )

        acceptJob = scope.launch {
            try {
                val ss = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
                serverSocket = ss
                startUdpListener(port + 1, isHost = true)
                startHostBeaconBroadcaster(port)
                while (isActive && !ss.isClosed) {
                    val sock = ss.accept()
                    handleClientConnection(sock)
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.value = _state.value.copy(
                        errorMessage = e.message ?: "Host socket error"
                    )
                }
            }
        }
    }

    /**
     * Broadcasts host availability continuously so any phone joining the Hotspot discovers
     * this room in ~1 second without typing a single digit!
     */
    private fun startHostBeaconBroadcaster(tcpPort: Int) {
        beaconJob?.cancel()
        beaconJob = scope.launch {
            var sock: DatagramSocket? = null
            try {
                sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 700
                    bind(InetSocketAddress(DISCOVERY_PORT))
                }
                discoverySocket = sock
                val buf = ByteArray(512)
                var lastBroadcastMs = 0L
                while (isActive && !sock.isClosed && _state.value.role == LanRole.HOST) {
                    val now = System.currentTimeMillis()
                    val beaconBytes = buildBeaconJson(tcpPort).toByteArray(Charsets.UTF_8)
                    if (now - lastBroadcastMs >= 1000L) {
                        lastBroadcastMs = now
                        getBroadcastAddresses().forEach { addr ->
                            runCatching { sock.send(DatagramPacket(beaconBytes, beaconBytes.size, addr, DISCOVERY_PORT)) }
                        }
                    }
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        sock.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        if (text.contains(PROBE_MAGIC)) {
                            // Immediate direct reply to searching kid's phone!
                            runCatching {
                                sock.send(DatagramPacket(beaconBytes, beaconBytes.size, packet.address, DISCOVERY_PORT))
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // Continue loop
                    } catch (_: Exception) {
                        delay(150L)
                    }
                }
            } catch (_: Exception) {
                // Fallback if DISCOVERY_PORT already bound: still broadcast using ephemeral port
                runCatching {
                    val bSock = DatagramSocket().apply { broadcast = true }
                    while (isActive && _state.value.role == LanRole.HOST) {
                        val bytes = buildBeaconJson(tcpPort).toByteArray(Charsets.UTF_8)
                        getBroadcastAddresses().forEach { addr ->
                            runCatching { bSock.send(DatagramPacket(bytes, bytes.size, addr, DISCOVERY_PORT)) }
                        }
                        delay(1000L)
                    }
                    bSock.close()
                }
            } finally {
                runCatching { sock?.close() }
            }
        }
    }

    private fun buildBeaconJson(tcpPort: Int): String {
        val st = _state.value
        val hostPlayer = st.players.firstOrNull { it.isHost }
        val ip = detectLocalIp().also {
            if (it != st.localIp && st.role == LanRole.HOST) {
                _state.value = st.copy(localIp = it, hostIp = it)
            }
        }
        return JSONObject()
            .put("magic", BEACON_MAGIC)
            .put("ip", ip)
            .put("port", tcpPort)
            .put("host", hostPlayer?.nickname ?: "Host")
            .put("bs", hostPlayer?.badgeSymbol ?: "👑")
            .put("bc", hostPlayer?.badgeColorHex ?: 0xFFFFB703)
            .put("world", st.selectedWorldId)
            .put("mode", st.selectedMode.name)
            .put("count", st.players.size)
            .put("max", MAX_PLAYERS)
            .toString()
    }

    private fun handleClientConnection(socket: Socket) {
        scope.launch {
            var joinedId: String? = null
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(socket.getOutputStream(), true)
                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    val msg = JSONObject(line)
                    when (msg.optString("type")) {
                        "info" -> {
                            // Zero-IP discovery probe reply — doesn't occupy a player slot
                            val st = _state.value
                            val hostPlayer = st.players.firstOrNull { it.isHost }
                            writer.println(
                                JSONObject()
                                    .put("type", "info_reply")
                                    .put("port", st.tcpPort)
                                    .put("host", hostPlayer?.nickname ?: "Host")
                                    .put("bs", hostPlayer?.badgeSymbol ?: "👑")
                                    .put("bc", hostPlayer?.badgeColorHex ?: 0xFFFFB703)
                                    .put("world", st.selectedWorldId)
                                    .put("mode", st.selectedMode.name)
                                    .put("count", st.players.size)
                                    .put("max", MAX_PLAYERS)
                                    .toString()
                            )
                            return@launch
                        }
                        "join" -> {
                            if (_state.value.players.size >= MAX_PLAYERS) {
                                writer.println(JSONObject().put("type", "error").put("msg", "Room full (8/8)").toString())
                                socket.close()
                                return@launch
                            }
                            val pid = msg.optString("id")
                            joinedId = pid
                            clientWriters[pid] = writer
                            clientAddresses[pid] = socket.inetAddress
                            val lp = LobbyPlayer(
                                id = pid,
                                nickname = msg.optString("name", "Player").take(16).ifBlank { "Player" },
                                heroId = msg.optString("hero", "blaze"),
                                skinId = msg.optString("skin", "default_skin"),
                                team = _state.value.players.size % 2,
                                isHost = false,
                                badgeSymbol = msg.optString("bs", "⭐"),
                                badgeColorHex = msg.optLong("bc", 0xFF38BDF8)
                            )
                            val updated = _state.value.players.filterNot { it.id == pid } + lp
                            _state.value = _state.value.copy(
                                players = updated,
                                lastPlayerJoinTick = System.currentTimeMillis()
                            )
                            broadcastLobbyState()
                        }
                        "update" -> {
                            val pid = msg.optString("id")
                            val updated = _state.value.players.map {
                                if (it.id == pid) {
                                    it.copy(
                                        nickname = msg.optString("name", it.nickname).take(16),
                                        heroId = msg.optString("hero", it.heroId),
                                        skinId = msg.optString("skin", it.skinId),
                                        team = msg.optInt("team", it.team),
                                        badgeSymbol = msg.optString("bs", it.badgeSymbol),
                                        badgeColorHex = msg.optLong("bc", it.badgeColorHex)
                                    )
                                } else it
                            }
                            _state.value = _state.value.copy(players = updated)
                            broadcastLobbyState()
                        }
                        "emote" -> {
                            val fromId = msg.optString("id", "")
                            val from = msg.optString("name", "Hero")
                            val text = msg.optString("text", "")
                            if (fromId.isNotBlank() && text.isNotBlank()) {
                                pendingEmotes[fromId] = text to (System.currentTimeMillis() + 3200L)
                            }
                            _state.value = _state.value.copy(lastEmote = from to text)
                            broadcastJson(msg)
                        }
                    }
                }
            } catch (_: Exception) {
                // Client disconnected gracefully
            } finally {
                joinedId?.let { id ->
                    clientWriters.remove(id)
                    clientAddresses.remove(id)
                    snapshotsMap.remove(id)
                    pendingEmotes.remove(id)
                    _remoteSnapshots.value = snapshotsMap.values.toList()
                    _state.value = _state.value.copy(
                        players = _state.value.players.filterNot { it.id == id }
                    )
                    broadcastLobbyState()
                }
                runCatching { socket.close() }
            }
        }
    }

    fun joinRoom(
        hostIp: String,
        port: Int = DEFAULT_TCP_PORT,
        nickname: String,
        heroId: String,
        skinId: String,
        badgeSymbol: String = "⭐",
        badgeColorHex: Long = 0xFF38BDF8
    ) {
        leaveRoom()
        val cleanIp = hostIp.trim()
        if (cleanIp.isEmpty()) {
            _state.value = _state.value.copy(errorMessage = "No host found yet")
            return
        }
        acquireMulticastLock()
        _state.value = _state.value.copy(
            role = LanRole.CLIENT,
            connected = false,
            hostIp = cleanIp,
            tcpPort = port,
            udpPort = port + 1,
            localIp = detectLocalIp(),
            errorMessage = null,
            statusMessage = "Connecting..."
        )
        readJob = scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(cleanIp, port), 2600)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                writer.println(
                    JSONObject()
                        .put("type", "join")
                        .put("id", localPlayerId)
                        .put("name", nickname.trim().take(16).ifBlank { "Player" })
                        .put("hero", heroId)
                        .put("skin", skinId)
                        .put("bs", badgeSymbol)
                        .put("bc", badgeColorHex)
                        .toString()
                )
                startUdpListener(port + 1, isHost = false)
                _state.value = _state.value.copy(
                    connected = true,
                    statusMessage = "Connected!",
                    lastPlayerJoinTick = System.currentTimeMillis()
                )

                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    val msg = JSONObject(line)
                    when (msg.optString("type")) {
                        "lobby" -> {
                            val arr = msg.optJSONArray("players") ?: JSONArray()
                            val parsed = mutableListOf<LobbyPlayer>()
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                parsed.add(
                                    LobbyPlayer(
                                        id = o.optString("id"),
                                        nickname = o.optString("name"),
                                        heroId = o.optString("hero"),
                                        skinId = o.optString("skin"),
                                        team = o.optInt("team"),
                                        isHost = o.optBoolean("host"),
                                        badgeSymbol = o.optString("bs", "⭐"),
                                        badgeColorHex = o.optLong("bc", 0xFF38BDF8)
                                    )
                                )
                            }
                            _state.value = _state.value.copy(
                                players = parsed,
                                selectedWorldId = msg.optString("world", _state.value.selectedWorldId),
                                selectedMode = runCatching { GameMode.valueOf(msg.optString("mode")) }.getOrDefault(_state.value.selectedMode),
                                sharedSeed = msg.optLong("seed", _state.value.sharedSeed)
                            )
                        }
                        "start" -> {
                            _state.value = _state.value.copy(
                                selectedWorldId = msg.optString("world", _state.value.selectedWorldId),
                                selectedMode = runCatching { GameMode.valueOf(msg.optString("mode")) }.getOrDefault(_state.value.selectedMode),
                                sharedSeed = msg.optLong("seed", _state.value.sharedSeed),
                                matchStarted = true
                            )
                        }
                        "emote" -> {
                            val fromId = msg.optString("id", "")
                            val text = msg.optString("text", "")
                            if (fromId.isNotBlank() && text.isNotBlank()) {
                                pendingEmotes[fromId] = text to (System.currentTimeMillis() + 3200L)
                            }
                            _state.value = _state.value.copy(
                                lastEmote = msg.optString("name") to text
                            )
                        }
                        "error" -> {
                            _state.value = _state.value.copy(errorMessage = msg.optString("msg"))
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.value = _state.value.copy(
                        connected = false,
                        errorMessage = "Could not connect. Check Hotspot!"
                    )
                    // Resume auto-discovery so the kid can tap again when ready
                    startDiscovery(port)
                }
            }
        }
    }

    fun updateHostSettings(worldId: String, mode: GameMode) {
        if (_state.value.role != LanRole.HOST) return
        _state.value = _state.value.copy(selectedWorldId = worldId, selectedMode = mode)
        broadcastLobbyState()
    }

    fun updateLocalIdentity(
        nickname: String,
        heroId: String,
        skinId: String,
        team: Int,
        badgeSymbol: String,
        badgeColorHex: Long
    ) {
        val cleanName = nickname.trim().take(16).ifBlank { "Hero" }
        val st = _state.value
        if (st.role == LanRole.HOST) {
            _state.value = st.copy(
                players = st.players.map {
                    if (it.id == localPlayerId) {
                        it.copy(
                            nickname = cleanName,
                            heroId = heroId,
                            skinId = skinId,
                            team = team,
                            badgeSymbol = badgeSymbol,
                            badgeColorHex = badgeColorHex
                        )
                    } else it
                }
            )
            broadcastLobbyState()
        } else if (st.role == LanRole.CLIENT) {
            scope.launch {
                runCatching {
                    clientSocket?.getOutputStream()?.let { out ->
                        PrintWriter(out, true).println(
                            JSONObject()
                                .put("type", "update")
                                .put("id", localPlayerId)
                                .put("name", cleanName)
                                .put("hero", heroId)
                                .put("skin", skinId)
                                .put("team", team)
                                .put("bs", badgeSymbol)
                                .put("bc", badgeColorHex)
                                .toString()
                        )
                    }
                }
            }
        }
    }

    fun startMultiplayerMatch() {
        val st = _state.value
        if (st.role != LanRole.HOST) return
        val newSeed = System.currentTimeMillis() and 0xFFFFFL
        _state.value = st.copy(sharedSeed = newSeed, matchStarted = true)
        broadcastJson(
            JSONObject()
                .put("type", "start")
                .put("world", st.selectedWorldId)
                .put("mode", st.selectedMode.name)
                .put("seed", newSeed)
        )
    }

    fun resetMatchStartedFlag() {
        _state.value = _state.value.copy(matchStarted = false)
    }

    fun sendEmote(senderName: String, phrase: String) {
        val msg = JSONObject()
            .put("type", "emote")
            .put("id", localPlayerId)
            .put("name", senderName)
            .put("text", phrase)
        _state.value = _state.value.copy(lastEmote = senderName to phrase)
        if (_state.value.role == LanRole.HOST) {
            broadcastJson(msg)
        } else if (_state.value.role == LanRole.CLIENT) {
            scope.launch {
                runCatching {
                    clientSocket?.getOutputStream()?.let { out ->
                        PrintWriter(out, true).println(msg.toString())
                    }
                }
            }
        }
    }

    fun publishLocalSnapshot(snapshot: RemotePlayerSnapshot) {
        val st = _state.value
        if (st.role == LanRole.NONE || !st.connected) return
        val sock = udpSocket ?: return
        scope.launch {
            runCatching {
                val payload = JSONObject()
                    .put("id", localPlayerId)
                    .put("n", snapshot.nickname)
                    .put("h", snapshot.heroId)
                    .put("s", snapshot.skinId)
                    .put("x", snapshot.x.toDouble())
                    .put("y", snapshot.y.toDouble())
                    .put("vx", snapshot.vx.toDouble())
                    .put("vy", snapshot.vy.toDouble())
                    .put("f", snapshot.facing.toDouble())
                    .put("fl", snapshot.isFlying)
                    .put("sh", snapshot.isShooting)
                    .put("ht", snapshot.isHurt)
                    .put("hp", snapshot.hp)
                    .put("mhp", snapshot.maxHp)
                    .put("lv", snapshot.lives)
                    .put("tm", snapshot.team)
                    .put("sc", snapshot.score)
                    .put("bs", snapshot.badgeSymbol)
                    .put("bc", snapshot.badgeColorHex)
                    .put("ih", st.role == LanRole.HOST)
                    .put("em", snapshot.emoteText ?: "")
                    .toString()
                    .toByteArray(Charsets.UTF_8)

                if (st.role == LanRole.HOST) {
                    clientAddresses.values.forEach { addr ->
                        sock.send(DatagramPacket(payload, payload.size, addr, st.udpPort))
                    }
                } else {
                    val hostAddr = InetAddress.getByName(st.hostIp)
                    sock.send(DatagramPacket(payload, payload.size, hostAddr, st.udpPort))
                }
            }
        }
    }

    private fun startUdpListener(port: Int, isHost: Boolean) {
        udpListenJob?.cancel()
        runCatching { udpSocket?.close() }
        udpListenJob = scope.launch {
            runCatching {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
                udpSocket = sock
                val buf = ByteArray(1400)
                while (isActive && !sock.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    sock.receive(packet)
                    val txt = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val o = JSONObject(txt)
                    val pid = o.optString("id")
                    if (pid.isBlank() || pid == localPlayerId) continue
                    val now = System.currentTimeMillis()
                    val pending = pendingEmotes[pid]?.takeIf { it.second > now }?.first
                    val rawEmote = o.optString("em", "").takeIf { it.isNotBlank() } ?: pending
                    snapshotsMap[pid] = RemotePlayerSnapshot(
                        playerId = pid,
                        nickname = o.optString("n", "Hero"),
                        heroId = o.optString("h", "blaze"),
                        skinId = o.optString("s", "default_skin"),
                        x = o.optDouble("x", 0.0).toFloat(),
                        y = o.optDouble("y", 0.0).toFloat(),
                        facing = o.optDouble("f", 1.0).toFloat(),
                        isFlying = o.optBoolean("fl", false),
                        hp = o.optInt("hp", 100),
                        maxHp = o.optInt("mhp", 100),
                        lives = o.optInt("lv", 1),
                        team = o.optInt("tm", 0),
                        score = o.optInt("sc", 0),
                        badgeSymbol = o.optString("bs", "⭐"),
                        badgeColorHex = o.optLong("bc", 0xFFFFB703),
                        isHost = o.optBoolean("ih", false),
                        vx = o.optDouble("vx", 0.0).toFloat(),
                        vy = o.optDouble("vy", 0.0).toFloat(),
                        isShooting = o.optBoolean("sh", false),
                        isHurt = o.optBoolean("ht", false),
                        emoteText = rawEmote
                    )
                    _remoteSnapshots.value = snapshotsMap.values.toList()
                    if (isHost) {
                        clientAddresses.forEach { (otherId, addr) ->
                            if (otherId != pid) {
                                runCatching {
                                    sock.send(DatagramPacket(packet.data, packet.length, addr, port))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun broadcastLobbyState() {
        val st = _state.value
        val arr = JSONArray()
        st.players.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.nickname)
                    .put("hero", p.heroId)
                    .put("skin", p.skinId)
                    .put("team", p.team)
                    .put("host", p.isHost)
                    .put("bs", p.badgeSymbol)
                    .put("bc", p.badgeColorHex)
            )
        }
        broadcastJson(
            JSONObject()
                .put("type", "lobby")
                .put("world", st.selectedWorldId)
                .put("mode", st.selectedMode.name)
                .put("seed", st.sharedSeed)
                .put("players", arr)
        )
    }

    private fun broadcastJson(obj: JSONObject) {
        val line = obj.toString()
        scope.launch {
            clientWriters.values.forEach { writer ->
                runCatching { writer.println(line) }
            }
        }
    }

    fun leaveRoom() {
        acceptJob?.cancel()
        readJob?.cancel()
        udpListenJob?.cancel()
        beaconJob?.cancel()
        discoveryJob?.cancel()
        gatewayProbeJob?.cancel()
        clientWriters.clear()
        clientAddresses.clear()
        snapshotsMap.clear()
        discoveredMap.clear()
        pendingEmotes.clear()
        _remoteSnapshots.value = emptyList()
        runCatching { serverSocket?.close() }
        runCatching { clientSocket?.close() }
        runCatching { udpSocket?.close() }
        runCatching { discoverySocket?.close() }
        serverSocket = null
        clientSocket = null
        udpSocket = null
        discoverySocket = null
        releaseMulticastLock()
        _state.value = LanState(localIp = detectLocalIp(), suggestedHostIp = detectGatewayIp() ?: "")
    }

    private fun getBroadcastAddresses(): List<InetAddress> {
        val set = linkedSetOf<InetAddress>()
        runCatching { set.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                ni.interfaceAddresses.forEach { ia ->
                    ia.broadcast?.let { set.add(it) }
                }
            }
        }
        runCatching { set.add(InetAddress.getByName("192.168.43.255")) }
        runCatching { set.add(InetAddress.getByName("192.168.49.255")) }
        return set.toList()
    }

    private fun detectGatewayIp(): String? {
        val ctx = context ?: return null
        // 1. ConnectivityManager link default route gateway (modern API 23+)
        runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val props = cm?.getLinkProperties(network)
            props?.routes?.forEach { route ->
                val gw = route.gateway
                if (gw is Inet4Address && !gw.isAnyLocalAddress && !gw.isLoopbackAddress) {
                    val ip = gw.hostAddress
                    if (!ip.isNullOrBlank() && (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172."))) {
                        return ip
                    }
                }
            }
        }
        // 2. WifiManager DHCP gateway fallback
        @Suppress("DEPRECATION")
        runCatching {
            val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val gwInt = wm?.dhcpInfo?.gateway ?: 0
            if (gwInt != 0) {
                val ip = "${gwInt and 0xFF}.${gwInt shr 8 and 0xFF}.${gwInt shr 16 and 0xFF}.${gwInt shr 24 and 0xFF}"
                if (ip != "0.0.0.0") return ip
            }
        }
        return null
    }

    private fun detectLocalIp(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
            "192.168.43.1"
        }.getOrDefault("192.168.43.1")
    }
}
