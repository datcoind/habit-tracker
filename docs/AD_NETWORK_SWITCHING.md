# Next-Gen network stack

Bản triển khai mới thay provider Java port từ sdk-lutech bằng provider Kotlin viết
trực tiếp theo API SDK. `sdk-lutech` là tham khảo ban đầu, không là source set hay
runtime dependency. Module `ads/` cũ không được sửa trong lần triển khai mới.

## Phân tách SDK theo variant

- `app:nextgenDebug/Release` → `ads-switch` → Next-Gen + MAX/InMobi/LevelPlay/
  Liftoff/Meta/Unity → core Kotlin.
- `app:legacyDebug/Release` → `ads` cũ. File app tích hợp cũ nằm nguyên nội dung ở
  `app/src/legacy`; module `ads/` giữ nguyên. SHA256 được đối chiếu khi tách source set.
- `ads-admob` wrapper cũ không nằm trong new stack/settings nữa. Google provider
  mới chỉ là `GMA_NEXTGEN`; key `admob` không được router mới chấp nhận.
- Next-Gen không được trộn `play-services-ads`/`play-services-ads-lite` trong APK.

## Code chính

| Module | Implementation mới | SDK |
| --- | --- | --- |
| ads-network-core | Kotlin protocol, slots, NetworkAds, SwitchState, lifecycle/reward rules | SDK-neutral |
| ads-nextgen | NextGenAdapter.kt, NextGenInitializer | Google 1.7.0 |
| ads-applovin | AppLovinAdapter.kt | MAX 13.6.2 |
| ads-inmobi | InMobiAdapter.kt | InMobi 11.2.0 |
| ads-ironsource | IronSourceAdapter.kt | LevelPlay 9.4.2 |
| ads-liftoff | LiftoffAdapter.kt | Vungle 7.4.3 |
| ads-meta | MetaAdapter.kt | Audience Network 6.18.0 |
| ads-unity | UnityAdapter.kt | Unity 4.17.0 |

Pin các phiên bản SDK đang kiểm tra; không tuyên bố là bản mới nhất của mọi vendor.
Không chia sẻ một singleton LevelPlay ad giữa nhiều placement. Unity rewarded
chờ callback load thật. SDK failure không được báo thành success. Native roots,
media views và tracking registration thuộc SDK từng vendor.

## App integration

`AppNetworkAds` singleton là entry point runtime: đọc asset config, configure
provider, lưu selection/enabled, cập nhật UMP, load và tracking. Koin đăng ký
repository và ViewModel; màn **Me → General → Ad network** chọn network, format,
bật/tắt, load ad và mở privacy options. Inter của luồng Habit được chèn tại các lần chuyển màn từ Home trở đi, bao gồm Back đã xác nhận. Tick/check, thay đổi filter và mở/hủy dialog không chuyển màn không chèn inter. Xem `HABIT_NAVIGATION_ADS.md`.

`AdNetworkRepository` là interface domain; ViewModel không giữ Activity/View.
Activity/View lifecycle nằm ở Fragment/provider. Bản Next-Gen dùng cùng router
cho màn chọn mạng và helpers splash/native/banner/interstitial/reward. Các helper
cũ vẫn là bản legacy nguyên vẹn trong source set riêng.

Google demo IDs chỉ fallback trong debug. Production IDs và partner CMP đều trống/
khóa cho đến khi publisher cấu hình. Service không coi UMP canRequestAds là consent
personalization của từng vendor. Meta cần auction payload thực. Không tạo ads/revenue
hoặc reward giả.

Paid SDK callbacks đi qua event `paid_ad_impression` với các key micros, currency,
precision, actual ad unit, configured provider, format và placement. Dùng currency
SDK trả về. Raw provider/MMP metadata chưa có trong neutral event không được bịa
thành một served network khác. SDK không có ILRD bridge không phát revenue giả.

## Đối chiếu Google chính thức

Đọc repository [gma-next-gen-sdk-android-examples](https://github.com/googleads/gma-next-gen-sdk-android-examples/tree/main),
commit `7a81fd9b430276eb09da378e462d7a1f04dc92a0`:

- `MainActivity.kt`/consent manager: UMP trước init; IO initialization và readiness.
- `interstitial/InterstitialSingleLoadFragment.kt`: AdRequest, AdLoadCallback,
  InterstitialAdEventCallback và single-use show.
- `rewarded/RewardedSingleLoadFragment.kt`: reward callback riêng với dismissal.
- `banner/BannerFragment.kt`: SDK AdView/BannerAdRequest và destroy.
- `native/NativeFragment.kt`: NativeAdLoader/NativeAdRequest, asset views,
  registerNativeAd và cleanup.
- `appopen/AppOpenAdManager.kt`: App Open format thực, không substitute interstitial.

Provider mới không import `com.google.android.gms.ads.*`; string APPLICATION_ID ở
manifest là key UMP được Google yêu cầu, không có nghĩa dùng legacy SDK.

## Xác minh

Hai biến thể, core/provider unit tests, lint và provider discovery APK được build
độc lập. Kết quả cuối được cập nhật sau khi chạy, không suy ra live fill từ compile.

[Hướng dẫn chạy app và cấu hình đầy đủ](../ads-switch/USAGE.md).
