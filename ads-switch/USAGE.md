# Sử dụng network switch với Next-Gen

## 1. Chọn bản app đúng

Mở root `habit-tracker`, Sync Gradle, chọn **nextgenDebug** trong Build Variants.

```bash
bash gradlew :app:assembleNextgenDebug
```

- `nextgen`: chỉ Google Next-Gen + sáu network provider mới.
- `legacy`: dùng module `ads/` và Google SDK cũ như trước. Source module `ads/`
  không bị sửa trong lần triển khai này. Các file tích hợp app cũ được giữ nguyên
  nội dung ở `app/src/legacy`, có bản tương ứng ở `app/src/nextgen`.
- Hai SDK Google không cùng xuất hiện trong một APK. Không thêm `ads` hoặc
  `play-services-ads` vào dependency của variant Next-Gen.

Build bản cũ khi cần:

```bash
bash gradlew :app:assembleLegacyDebug
```

## 2. Chuyển mạng ngay trong app

Vào **Me → General → Ad network**:

1. Chọn `nextgen`, `applovin`, `inmobi`, `ironsource`, `liftoff`, `meta` hoặc `unity`.
2. **Enable network ads** mặc định bật cho cài đặt mới để hỗ trợ Splash. Lựa chọn tắt đã lưu được giữ nguyên.
3. Chọn format có hỗ trợ.
4. Bấm **Load configured ad**. App cập nhật UMP và hiển thị form nếu cần trước khi
   request. Native/banner xuất hiện trong preview; fullscreen được show khi host hợp lệ.
5. Bấm **Privacy choices** để mở lựa chọn riêng tư của UMP.

Lựa chọn được lưu trong SharedPreferences riêng; không làm thay đổi data Habit.
Khi đổi network, request/cache cũ bị hủy. Đang fullscreen hoặc native overlay sẽ
trả BUSY, cần đợi đóng quảng cáo. Không khởi tạo tất cả SDK khi mở app.

Bản debug dùng Google demo units khi chưa có unit Google được cấu hình. Release
không dùng fallback demo units. Google App ID lấy từ manifest theo build type.
SDK/UMP vẫn cần App ID và privacy message được cấu hình hợp lệ ở tài khoản.

## 3. Điền key và ad unit

Sửa `app/src/main/assets/ad_networks.json`. Không đặt secret server-side vào APK.

| Network | parameters | Ghi chú |
| --- | --- | --- |
| nextgen | `appId` lấy từ manifest | Google Next-Gen, không phải SDK AdMob cũ |
| applovin | `sdkKey` | MAX ad unit ID |
| inmobi | `accountId` | Placement ID dạng số |
| ironsource | `appKey` | LevelPlay ad unit ID |
| liftoff | `appId` | Liftoff placement ID |
| meta | `placementIds`, phân tách `;` | Cần auction payload thật cho mỗi request |
| unity | `gameId` | Unity ad unit/placement ID |

Ví dụ MAX (thay các placeholder):

```json
{
  "parameters": {"sdkKey": "YOUR_MAX_SDK_KEY"},
  "cmpConfigured": false,
  "placements": {
    "preview_banner": ["YOUR_BANNER_ID"],
    "preview_interstitial": ["YOUR_INTERSTITIAL_ID"],
    "preview_rewarded": ["YOUR_REWARDED_ID"],
    "preview_native": ["YOUR_NATIVE_ID"],
    "preview_app_open": ["YOUR_APP_OPEN_ID"],
    "inter_in_app": ["YOUR_INTERSTITIAL_ID"]
  }
}
```

`cmpConfigured` là thông tin publisher đã cấu hình vendor đó trong CMP/dashboard,
không phải đồng ý của user. Chỉ đặt true sau khi cấu hình đúng; router vẫn kiểm tra
UMP/eligibility ở runtime. Mặc định các vendor ngoài Google bị khóa trước load.
Không suy ra `hasConsent=true` từ `canRequestAds=true` vì ads có thể chỉ contextual.
CMP có signal riêng có thể gọi `router.updatePrivacy(context, network, signals)`;
SDK cũng có các yêu cầu TCF/GPP/vendor riêng cần hoàn tất tại tài khoản.

`NetworkSettings.testMode` hiện truyền vào Unity. MAX, LevelPlay, Meta, InMobi,
Liftoff cần test device/test mode theo dashboard/SDK của từng vendor. Không dùng
ad ID Google cho một vendor khác.

## 4. API trong app

`AppNetworkAds` được đăng ký singleton bằng Koin. `AdNetworkViewModel` dùng
repository interface để đọc/lưu selection; Fragment phụ trách Activity/View lifecycle.

```kotlin
val ads: AppNetworkAds by inject()

// Gọi trên main. False khi đang hiển thị fullscreen/overlay hoặc key không hợp lệ.
val changed = ads.select("unity")
```

App service cũng được dùng trong các helper ads ở `app/src/nextgen/.../ads/AdExt.kt`.
Các placement key hiện có như `inter_in_app`, `native_language`, `banner_home`
được giữ nguyên. Existing Remote Config/placement flags tiếp tục kiểm tra trước
load các placement đó; việc mở màn preview không tạo interruption trên Today.

Load mới sau consent, ví dụ interstitial:

```kotlin
ads.gatherConsent(activity) { allowed ->
    if (allowed) {
        val placement = ads.placement("inter_in_app", AdFormat.INTERSTITIAL)
        ads.load(activity, viewLifecycleOwner, placement, object : AdEvents {
            override fun onClosed() { /* tiếp tục flow */ }
            override fun onShowFailed(failure: AdFailure) { /* bỏ loading */ }
        }, object : AdLoadListener {
            override fun onLoaded(ad: LoadedAd) { ad.show(activity) }
            override fun onFailure(failure: AdFailure) { /* không navigate từ owner đã destroy */ }
        })
    }
}
```

`AppNetworkAds.load` là entry point có tracking paid event của app. Đừng tự gọi
provider SDK để tránh vượt consent/ownership; đừng trộn controller của `ads/` với
router mới. MMP có thể nối thêm qua `AdEvents.onPaid`.

## 5. Banner/native/reward và Meta

- Banner: trong `onLoaded`, lấy `ad.bannerView()` và attach container; gọi close
  khi bỏ placement. Không gọi show cho banner.
- Native: `ad.render(UnifiedNativeAdViewBinder(context))` trả SDK-native root.
  Mỗi provider đăng ký media, CTA và AdChoices bằng SDK riêng. Không dùng một
  Google NativeAdView cho tất cả vendor.
- Rewarded: chỉ cấp thưởng ở `AdEvents.onReward`, không cấp ở load/close/impression.
- Native/App Open không có ở mọi SDK: kiểm tra `network.formats`. Unity/LevelPlay
  không quảng cáo hỗ trợ native; Liftoff không giả lập App Open bằng interstitial.
- Meta: màn preview báo rõ cần auction; không giả tạo payload hoặc bypass bidding.
  Khi có server auction được phép, truyền kết quả đúng request:

```kotlin
val placement = ads.placement(
    "inter_in_app", AdFormat.INTERSTITIAL,
    bidPayload = auctionResultPayload
)
```

Core truyền payload đó cho `withBid` của Meta SDK. Không lưu/replay payload trong
Remote Config. Bidding integration/server/account không thể được thay bằng code UI.

## 6. Dùng library ở project khác

```kotlin
implementation(project(":ads-switch"))
```

Hoặc core + Next-Gen và các provider cần dùng. Namespace API chung:
`com.ads.network.switching`; Google provider: `com.ads.nextgen.sdk.NextGenAdapter`.

Standalone host cần tạo một `NetworkAds(ConsentGate { ... })`, configure các
`NetworkSettings` trước init, sau đó select/load. Google cần `parameters["appId"]`;
UMP cần cùng application ID ở manifest. Init chỉ diễn ra ở lần load hợp lệ đầu
và được chia sẻ giữa request, Google init chạy trên IO và callback UI về main.

## 7. Kiểm tra

```bash
bash gradlew :app:assembleNextgenDebug :app:assembleLegacyDebug
bash gradlew :ads-network-core:testDebugUnitTest :ads-nextgen:testDebugUnitTest :app:testNextgenDebugUnitTest
bash gradlew :ads-switch:connectedDebugAndroidTest
```

Bài instrumentation cuối kiểm tra provider discovery, không gửi request quảng cáo
thật. Tests/build không thay thế nghiệm thu ad fill, CMP và revenue bằng tài khoản
thực. Lint và số test thực chạy được ghi ở tài liệu kiến trúc.

Native medium Intro dùng placement `native_intro`, preload từ Splash chỉ khi còn vào Intro. Inter điều hướng dùng `inter_in_app` cho mỗi chuyển màn từ Home trở đi, kể cả Back sau xác nhận. Xem [chi tiết luồng](../docs/HABIT_NAVIGATION_ADS.md).
