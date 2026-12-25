package com.example.base.ads

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class ConfigAds(
    @SerialName("config_native")
    val configNative: List<NativeConfig> = emptyList(),
    @SerialName("config_screen_language")
    val configScreenLanguage: ScreenLanguageConfig = ScreenLanguageConfig(),
    @SerialName("config_screen_onboarding")
    val configScreenOnboarding: ScreenOnboardingConfig = ScreenOnboardingConfig()
)

@Serializable
data class NativeConfig(
    @SerialName("name")
    val name: String = "",
    @SerialName("button_cta")
    val buttonCta: ButtonConfig = ButtonConfig(),
    @SerialName("background")
    val background: BackgroundConfig = BackgroundConfig(),
    @SerialName("id_layout")
    val idLayout: Int = 0,
    @SerialName("content_text_color")
    val contentTextColor: String = "#000000"
)

@Serializable
data class ButtonConfig(
    @SerialName("start_color")
    val startColor: String = "#EC5B13",
    @SerialName("end_color")
    val endColor: String = "#EC5B13",
    @SerialName("color_left_to_right")
    val colorLeftToRight: Boolean = true,
    @SerialName("text_color")
    val textColor: String = "#FFFFFF",
    @SerialName("is_stroke")
    val isStroke: Boolean = false,
    @SerialName("stroke_color")
    val strokeColor: String = "#FFFFFF",
    @SerialName("stroke_size")
    val strokeSize: Int = 0,
    @SerialName("corner_radius")
    val cornerRadius: Int = 0
)

@Serializable
data class BackgroundConfig(
    val color: String = "#FFFFFF",
    @SerialName("is_stroke")
    val isStroke: Boolean = false,
    @SerialName("stroke_color")
    val strokeColor: String = "#FFFFFF",
    @SerialName("stroke_size")
    val strokeSize: Int = 0,
    @SerialName("corner_radius")
    val cornerRadius: Int = 0
)

@Serializable
data class ScreenLanguageConfig(
    @SerialName("button_done")
    val buttonDone: ButtonDoneConfig = ButtonDoneConfig()
)

@Serializable
data class ButtonDoneConfig(
    @SerialName("is_delay")
    val isDelay: Boolean = false,
    @SerialName("time_delay")
    val timeDelay: Long = 0,
    val type: Int = 0
)

@Serializable
data class ScreenOnboardingConfig(
    @SerialName("type_button_close")
    val typeButtonClose: Int = 0,
    @SerialName("time_delay")
    val timeDelay: Long = 0,
    @SerialName("button_next")
    val buttonNext: ButtonConfig = ButtonConfig(),
    @SerialName("pager_onboard")
    val pagerOnboard: PagerOnboardConfig = PagerOnboardConfig()
)

@Serializable
data class PagerOnboardConfig(
    @SerialName("onboard_1")
    val onboard1: Boolean = true,
    @SerialName("onboard_2")
    val onboard2: Boolean = true,
    @SerialName("onboard_native_full")
    val onboardNativeFull: Boolean = true,
    @SerialName("onboard_3")
    val onboard3: Boolean = true,
)