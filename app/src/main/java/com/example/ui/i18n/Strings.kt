package com.example.ui.i18n

import com.example.data.model.AppLanguage

fun tr(lang: AppLanguage, ar: String, en: String): String =
    if (lang == AppLanguage.AR) ar else en
