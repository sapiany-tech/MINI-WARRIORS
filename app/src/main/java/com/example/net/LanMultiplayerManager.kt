package com.example.net

import com.example.data.model.GameMode
import com.example.engine.RemotePlayerSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
    val ready: Boolean = true
)

enum class LanRole { NONE, HOST, CLIENT }

data class LanState(
    val role: LanRole = LanRole.NONE,
    val connected: Boolean = false,
    val localIp: String = "0.0.0.0",
    val hostIp: String = "",
    val tcpPort: Int = LanMultiplayerManager.DEFAULT_TCP_PORT,
    val udpPort: Int = LanMultiplayerManager.DEFAULT_UDP_PORT,
    val maxPlayers: Int = 8,
    val selectedWorldId: String = "green_valley",
    val selectedMode: GameMode = GameMode.FREE_FOR_ALL,
    val sharedSeed: Long = 1001L,
    val matchStarted: Boolean = false,
    val players: List<LobbyPlayer> = emptyList(),
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val lastEmote: Pair<String, String>? = null // senderNickname to phrase
)

class LanMultiplayerManager {
    companion object {
        const val DEFAULT_TCP_PORT = 24860
        const val DEFAULT_UDP_PORT = 24861
        const val MAX_PLAYERS = 8
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(LanState(localIp = detectLocalIp()))
    val state: StateFlow<LanState> = _state.asStateFlow()

    private val _remoteSnapshots = MutableStateFlow<List<RemotePlayerSnapshot>>(emptyList())
    val remoteSnapshots: StateFlow<List<RemotePlayerSnapshot>> = _remoteSnapshots.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var udpSocket: DatagramSocket? = null
    private val clientWriters = ConcurrentHashMap<String, PrintWriter>()
    private val clientAddresses = ConcurrentHashMap<String, InetAddress>()
    private val snapshotsMap = ConcurrentHashMap<String, RemotePlayerSnapshot>()

    private var acceptJob: Job? = null
    private var readJob: Job? = null
    private var udpListenJob: Job? = null

    val localPlayerId: String = "p_${System.nanoTime().toString(16).takeLast(6)}"

    fun refreshLocalIp() {
        _state.value = _state.value.copy(localIp = detectLocalIp())
    }

    fun hostRoom(
        nickname: String,
        heroId: String,
        skinId: String,
        worldId: String,
        mode: GameMode,
        port: Int = DEFAULT_TCP_PORT
    ) {
        leaveRoom()
        val seed = System.currentTimeMillis() and 0xFFFFFL
        val ip = detectLocalIp()
        val hostEntry = LobbyPlayer(localPlayerId, nickname, heroId, skinId, team = 0, isHost = true, ready = true)
        _state.value = LanState(
            role = LanRole.HOST,
            connected = true,
            localIp = ip,
            hostIp = ip,
            tcpPort = port,
            udpPort = port + 1,
            selectedWorldId = worldId,
            selectedMode = mode,
            sharedSeed = seed,
            players = listOf(hostEntry),
            statusMessage = "Room hosted at $ip:$port"
        )

        acceptJob = scope.launch {
            try {
                val ss = ServerSocket(port)
                serverSocket = ss
                startUdpListener(port + 1, isHost = true)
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
                                nickname = msg.optString("name", "Player").take(14),
                                heroId = msg.optString("hero", "blaze"),
                                skinId = msg.optString("skin", "default_skin"),
                                team = _state.value.players.size % 2,
                                isHost = false
                            )
                            val updated = _state.value.players.filterNot { it.id == pid } + lp
                            _state.value = _state.value.copy(players = updated)
                            broadcastLobbyState()
                        }
                        "update" -> {
                            val pid = msg.optString("id")
                            val updated = _state.value.players.map {
                                if (it.id == pid) {
                                    it.copy(
                                        heroId = msg.optString("hero", it.heroId),
                                        skinId = msg.optString("skin", it.skinId),
                                        team = msg.optInt("team", it.team)
                                    )
                                } else it
                            }
                            _state.value = _state.value.copy(players = updated)
                            broadcastLobbyState()
                        }
                        "emote" -> {
                            val from = msg.optString("name", "Hero")
                            val text = msg.optString("text", "")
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
        skinId: String
    ) {
        leaveRoom()
        val cleanIp = hostIp.trim()
        if (cleanIp.isEmpty()) {
            _state.value = _state.value.copy(errorMessage = "Enter valid Host IP")
            return
        }
        _state.value = _state.value.copy(
            role = LanRole.CLIENT,
            connected = false,
            hostIp = cleanIp,
            tcpPort = port,
            udpPort = port + 1,
            localIp = detectLocalIp(),
            errorMessage = null,
            statusMessage = "Connecting to $cleanIp:$port..."
        )
        readJob = scope.launch {
            try {
                val sock = Socket(cleanIp, port)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                writer.println(
                    JSONObject()
                        .put("type", "join")
                        .put("id", localPlayerId)
                        .put("name", nickname)
                        .put("hero", heroId)
                        .put("skin", skinId)
                        .toString()
                )
                startUdpListener(port + 1, isHost = false)
                _state.value = _state.value.copy(connected = true, statusMessage = "Connected!")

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
                                        isHost = o.optBoolean("host")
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
                            _state.value = _state.value.copy(
                                lastEmote = msg.optString("name") to msg.optString("text")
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
                        errorMessage = "Host unreachable: ${e.message ?: "check Hotspot"}"
                    )
                }
            }
        }
    }

    fun updateHostSettings(worldId: String, mode: GameMode) {
        if (_state.value.role != LanRole.HOST) return
        _state.value = _state.value.copy(selectedWorldId = worldId, selectedMode = mode)
        broadcastLobbyState()
    }

    fun updateLocalSelection(heroId: String, skinId: String, team: Int) {
        val st = _state.value
        if (st.role == LanRole.HOST) {
            _state.value = st.copy(
                players = st.players.map {
                    if (it.id == localPlayerId) it.copy(heroId = heroId, skinId = skinId, team = team) else it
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
                                .put("hero", heroId)
                                .put("skin", skinId)
                                .put("team", team)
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
        val msg = JSONObject().put("type", "emote").put("name", senderName).put("text", phrase)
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
                    .put("f", snapshot.facing.toDouble())
                    .put("fl", snapshot.isFlying)
                    .put("hp", snapshot.hp)
                    .put("mhp", snapshot.maxHp)
                    .put("lv", snapshot.lives)
                    .put("tm", snapshot.team)
                    .put("sc", snapshot.score)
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
                val sock = DatagramSocket(port)
                udpSocket = sock
                val buf = ByteArray(1024)
                while (isActive && !sock.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    sock.receive(packet)
                    val txt = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val o = JSONObject(txt)
                    val pid = o.optString("id")
                    if (pid.isBlank() || pid == localPlayerId) continue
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
                        lives = o.optInt("lv", 3),
                        team = o.optInt("tm", 0),
                        score = o.optInt("sc", 0)
                    )
                    _remoteSnapshots.value = snapshotsMap.values.toList()
                    // Host relays client snapshots to all other peers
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
        clientWriters.clear()
        clientAddresses.clear()
        snapshotsMap.clear()
        _remoteSnapshots.value = emptyList()
        runCatching { serverSocket?.close() }
        runCatching { clientSocket?.close() }
        runCatching { udpSocket?.close() }
        serverSocket = null
        clientSocket = null
        udpSocket = null
        _state.value = LanState(localIp = detectLocalIp())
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
