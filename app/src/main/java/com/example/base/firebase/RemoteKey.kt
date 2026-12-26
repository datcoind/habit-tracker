package com.example.base.firebase

enum class RemoteKey(val key: String, val defaultValue: String) {
    ENABLE_ADS("enable_ads", "false"),
    IS_SHOW_LANGUAGE_SCREEN_REOPEN("is_show_language_screen_reopen", "false"),
    IS_SHOW_LANGUAGE_SCREEN("is_show_language_screen", "false"),
    IS_SHOW_ONBOARD_SCREEN("is_show_onboard_screen", "true"),
    IS_SHOW_INTER_SPLASH("is_show_inter_splash", "true"),
    TIMEOUT_SPLASH("timeout_splash", "15000"),
    ENABLE_PREMIUM("enable_premium", "true"),
    INTER_TIME_INTERVAL("inter_time_interval", "30000")
}
