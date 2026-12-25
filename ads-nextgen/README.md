# Google Mobile Ads Next-Gen

Implementation Kotlin mới gọi trực tiếp `com.google.android.libraries.ads.mobile.sdk`
1.7.0. Module này không còn chứa các controller/factory sao theo `ads/`.
`NextGenAdapter` cung cấp Google provider cho router trong `ads-network-core`.

Đã đối chiếu [Kotlin NextGenExample chính thức](https://github.com/googleads/gma-next-gen-sdk-android-examples/tree/main/kotlin/NextGenExample)
tại commit `7a81fd9b430276eb09da378e462d7a1f04dc92a0`.

| Phần | API SDK thực tế |
| --- | --- |
| Init | `MobileAds.initialize`, `InitializationConfig`, background IO, chờ callback |
| Banner | `AdView`, `BannerAdRequest`, `BannerAdEventCallback`, destroy view |
| Interstitial | `InterstitialAd.load`, `AdLoadCallback`, `InterstitialAdEventCallback` |
| Rewarded | `RewardedAd.load/show`, callback reward riêng, không cấp thưởng từ dismissal |
| App Open | `AppOpenAd.load/show`, `AppOpenAdEventCallback` |
| Native | `NativeAdLoader`, `NativeAdRequest`, `NativeAdView.registerNativeAd(ad, media)` |
| Revenue | `onAdPaid` của từng format, currency/micros thực từ SDK |
| Consent | Host dùng UMP trước init/load; không reset consent trong production |

Khởi tạo SDK và callback readiness chỉ một lần trên router; SDK callbacks được
đưa về main trước khi cập nhật UI. Native ẩn optional assets không có dữ liệu.
Native/banner/unshown ads được giải phóng khi bỏ handle; shown rewarded giữ
callback reward có thể đến sau dismissal. Coarse location mặc định tắt.

Dependency tối thiểu: core, GMA Next-Gen, UMP và coroutines. Không kéo Firebase,
Adjust, Facebook Core hay mediation adapter Google cũ vào library.

[Hướng dẫn tích hợp và chạy app](../ads-switch/USAGE.md).

Test riêng `NextGenInitializationTest` xác minh SDK init ở background và callback
về main, cùng việc thiếu App ID không gọi SDK. Test dùng initializer giả, không
được tính là kiểm thử live fill.
