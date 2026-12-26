package com.example.base.ads

enum class AdUnit(val unitName: String) {
    BANNER_SPLASH("banner_splash"),
    BANNER_IN_APP("banner_in_app"),
    BANNER_HOME("banner_home"),
    INTER_SPLASH("inter_splash"),
    INTER_IN_APP("inter_in_app"),
    NATIVE_INTRO("native_intro"),
    NATIVE_LANGUAGE("native_language"),
    NATIVE_LANGUAGE_DUP("native_language_dup"),
    NATIVE_OB_1("native_ob_1"),
    NATIVE_OB_23_FULL("native_ob_23_full"),
    NATIVE_OB_3("native_ob_3"),
    NATIVE_HOME("native_home"),
    NATIVE_IN_APP("native_in_app"),
    APP_OPEN("app_open"),
    APP_RESUME("app_resume"),
    REWARD_IN_APP("reward_in_app");

    companion object {
        fun fromUnitName(unitName: String): AdUnit? {
            return entries.find { it.unitName == unitName }
        }
    }
}
