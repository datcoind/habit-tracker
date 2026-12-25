# Network switching — Next-Gen stack

Bundle gồm Google Next-Gen và sáu provider Kotlin mới: AppLovin MAX, InMobi,
ironSource/LevelPlay, Liftoff, Meta Audience Network, Unity Ads. Các provider gọi
trực tiếp SDK của từng vendor, không còn dùng các class Java copy từ sdk-lutech.
Core Kotlin quản lý consent gate, single-flight init, priority IDs, timeout,
lifecycle, fullscreen reservation, late callback và reward một lần.

`ads-switch` không phụ thuộc `ads` cũ hoặc adapter AdMob SDK cũ.

Trong app chọn build variant **nextgenDebug**. Vào **Me → General → Ad network**
để chọn mạng, bật/tắt và load quảng cáo đã cấu hình. Selection được lưu và cùng
instance router được dùng cho các entry point ads của flavor Next-Gen.

[Hướng dẫn sử dụng](USAGE.md) · [Kiến trúc và xác minh](../docs/AD_NETWORK_SWITCHING.md)
