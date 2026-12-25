# Phân tích Habit Tracker và kế hoạch triển khai

## Phạm vi và độ tin cậy

Phân tích tĩnh ngày 24/12/2026 từ `apk/Habit-Tracker-Habit-Diary-1.4.0-arm64-v8a.xapk`. Package `habittracker.todolist.tickit.daily.planner`, phiên bản 1.4.0 (27); manifest XAPK khai báo minSdk 32, targetSdk 36. Gồm base, arm64-v8a và xxhdpi.

Đã dùng MCP ApkTool 3.0.3 giải mã thành công vào `apktool_mcp_server_workspace/habit-diary-1.4.0`. Có cảnh báo unresolved resource ở base vì ảnh nằm trong split. Không có MCP Jadx trong phiên; tra plugin không có kết quả. Đã chạy Jadx CLI, đọc được Java gồm IAPActivity; log cuối kiểm tra đạt 99%, chưa xác nhận toàn bộ decompile hoàn tất. Một số hàm không decompile được và tên/chuỗi bị làm rối. Không giải mã dữ liệu được bảo vệ, không sửa APK, không thử vượt thanh toán.

Người dùng đã mở JADX GUI nhưng công cụ desktop báo `Sky Computer Use service startup request failed`; không thể truy cập cửa sổ. Kết quả dưới đây là danh mục tính năng tìm thấy, không phải cam kết bao phủ mọi nhánh runtime/server. Chưa cài/chạy APK, đăng nhập, mua thử hoặc truy cập backend.

## Hiện trạng project

- Kotlin, XML/ViewBinding; app và module ads. Namespace/applicationId hiện là com.example.base.
- Đã có BaseFragment/BaseActivity/dialog, lifecycle Flow helpers, Koin, Navigation, startup, chọn ngôn ngữ, onboarding, consent UMP, quảng cáo, Firebase/Remote Config, tracking và các unit test nền tảng.
- MainFragment hiện chỉ có ngôn ngữ, privacy và host quảng cáo. Chưa có habit CRUD, Today, lịch sử, timer, journey hoặc đồng bộ nghiệp vụ.
- Room và Billing đã có dependency; không đồng nghĩa đã có database hoặc purchase flow. AppModule hiện chỉ đăng ký assets; VMModule đăng ký ViewModel ngôn ngữ.
- Giữ MVVM/Clean Architecture, Koin, XML và Fragment Navigation. Không sao chép kiến trúc nhiều Activity của APK.

## Danh mục tính năng tìm thấy

| Nhóm | Chức năng | Bằng chứng trong APK |
|---|---|---|
| Hướng dẫn | Chọn mục tiêu cá nhân, giờ bắt đầu/kết thúc ngày, thói quen đầu tiên, gợi ý kế hoạch và tutorial Today | NewUserGuideActivity, GuideResultActivity; strings 0x7f12019d–1b8, 487–48e |
| Tạo thói quen | Tạo thủ công hoặc từ thư viện preset theo chủ đề; tên, icon, màu, buổi trong ngày | HabitCreateActivity, BuildInHabitActivity, HabitEditActivity, adapters category/icon/color; assets/build_in_habit |
| Loại | Thói quen lặp lại, công việc một lần theo ngày, thói quen tiêu cực mặc định hoàn thành rồi bỏ đánh dấu khi vi phạm | strings 0x7f12038b–38d, 3a8–3a9, 3ea–3ec; Habit.type |
| Lịch | Hàng ngày, ngày cụ thể trong tuần, X ngày mỗi tuần/tháng/năm; ngày bắt đầu, ngày kết thúc hoặc sau X ngày | HabitConfig repeatMode/repeatFlag/startDate/endDate/endDayCount; strings 443, 54c–55b |
| Mục tiêu | Hoàn thành đơn giản, số lần lặp hoặc thời lượng; ghi nhận tiến độ | HabitConfig goalType/goalValue; HabitRecord progressValue/targetValue/lastAddValue |
| Today | Danh sách theo ngày/buổi, đánh dấu hoàn thành, cập nhật tiến độ, undo, skip, ngày nghỉ; thông báo đã hoàn thành toàn bộ | TodayAdapter; strings 12b, 17a, 435–436, 455–458, 487–48d |
| Quản lý | Sửa; cảnh báo tên trùng; archive/pause, kích hoạt lại; reset tiến độ; xóa kèm xác nhận | EditMorePop; Habit isArchived/isDeleted; strings 1b9–1bf, 1c5–1d2 |
| Nhật ký | Ghi chú theo habit, emoji/tâm trạng, draft; danh sách và chi tiết ghi chú | NotePopup, NoteDetailsActivity, HabitNote, HabitNoteDraft |
| Lịch sử | Calendar, histogram, thống kê tổng quan/chi tiết habit; completion rate, thời lượng/số lần trung bình, current/best streak, perfect days | StatisticsActivity, HabitDetailActivity, CalendarFragment helper, HistogramAdapter; strings 04b–04d, 1c3, 33a, 3b7 |
| Thành tích | Huy chương, danh sách thành tích, chia sẻ thành quả | MedalAllActivity, MedalAdapter/MedalAllAdapter; strings 1cc, 384–385, 42f–430 |
| Timer | Đếm thời gian, lưu tiến độ khi rời màn hình, tiếp tục, reset, thông báo đạt mục tiêu và xử lý gián đoạn | TimerActivity, CountDownView, TimerReminderActivity; strings 39a, 467–47f |
| Âm thanh | Cài âm báo global/habit/timer; lựa chọn nhạc/âm nền cho timer | SoundEffectActivity, MusicSettingActivity, PlaybackService, strings music_*; chỉ xác nhận cấu trúc, chưa kiểm tra tải/phát |
| Journey | Danh mục, giới thiệu, tham gia, task theo ngày, preview kế hoạch hai ngày tiếp theo, hoàn thành, thất bại, restart/reset/quit | journey/ui và journey/model; strings 201–24c, 3d9, 3df–3e1, 3fc–402 |
| Nhắc việc | Nhắc toàn cục và từng habit; giờ/phút, lặp, âm thanh, encouragement; hướng dẫn quyền notification/alarm và pin | HabitReminder; ReminderReceiver/JobService, ReminderActivity, permissionguide |
| Tài khoản/dữ liệu | Đăng nhập Google, đồng bộ/restore; xử lý tài khoản không dữ liệu; gộp habit/config/record/note/reminder/journey | MySyncWorker và các lớp merge*; strings 1d, 118, 312, 330–331, 41f–422, 433–434 |
| Thiết lập | Ngày đầu tuần, ranh giới sáng/chiều/tối/kết thúc ngày, ngôn ngữ, âm thanh, xóa dữ liệu, feedback, rate/share/privacy | GeneralSettingsActivity, TimeOfDayActivity, LanguageSetActivity, FeedbackActivity |
| Ngôn ngữ | en,de,es,fr,pt,ru,zh_CN,ar,tr,ja,ko trong danh sách asset | assets/app_languages.properties; không thấy tiếng Việt trong danh sách này |
| Kiếm tiền | Premium, giới hạn số habit miễn phí, quảng cáo; xem rewarded ad để mở thêm habit | IAPActivity, SkuDetail/SkuData; strings 0d3, 193, 3d4–3d8, 540 |

Facebook sync có thông báo **không còn hỗ trợ** (string 174); không đưa vào tính năng đang hoạt động. Không đủ bằng chứng để khẳng định có widget, AI, Health Connect, CSV export hoặc dark theme. Các debug Activity và SDK quảng cáo không được tính là chức năng sản phẩm. Chủ đề journey chứa nội dung sức khỏe; khi làm app riêng cần biên soạn và duyệt nội dung, không sao chép tuyên bố y khoa từ APK.

## IAP: mô hình thương mại và cách áp dụng hợp lệ

### Điều đã quan sát

- Paywall quảng bá unlimited habits, expert journeys và remove ads: resources 3d6, 3d7, 3d8.
- Có nội dung gói năm, trial 7 ngày rồi tính phí năm (188–189), và lifetime (32c). Đây là nội dung đóng gói, chưa chứng minh offer đang mở cho mọi tài khoản.
- IAPActivity tham chiếu SkuDetail.getProductDetails() và getPrice() trong smali; giá có đường lấy từ dữ liệu sản phẩm thay vì chỉ text tĩnh.
- Có giới hạn habit free và lựa chọn rewarded mở thêm một habit. Chưa xác nhận con số giới hạn, thời hạn quyền rewarded hay cách tính archived habits.
- Có luồng kết quả thành công/thất bại và theo dõi trạng thái khi paywall resume. Restore dữ liệu không đồng nghĩa restore giao dịch; chưa xác nhận nút/luồng khôi phục mua hàng cụ thể.
- Chưa xác nhận product IDs, base plan/offer IDs, giá từng quốc gia, chính sách grandfathering, server verification, refund/revoke và acknowledge. Không suy ra lỗ hổng từ việc thấy trạng thái premium cục bộ.

### Đề xuất cho app riêng

Dùng free tier có CRUD/check-in/nhắc việc/thống kê cơ bản; Premium mở unlimited habits, journeys và bỏ quảng cáo. Giới hạn free nên là tham số sản phẩm được chốt qua thử nghiệm, không giả định bằng APK. Gói năm và lifetime là lựa chọn để đánh giá; chỉ quảng bá trial khi Google trả offer hợp lệ cho người dùng.

Hiển thị paywall khi người dùng chạm giới hạn hoặc chọn journey trả phí và từ Settings. Đo paywall → chọn gói → bắt đầu mua → mua hợp lệ → quyền được cấp, renewal/churn/refund; không coi click mua là doanh thu. Rewarded là lựa chọn tự nguyện, chỉ cấp quyền khi callback thưởng hợp lệ và tránh cấp hai lần.

Luồng dự kiến: tải ProductDetails → hiển thị giá/kỳ hạn/offer được trả về → Play Billing → xác minh backend → cấp entitlement → acknowledge. Khôi phục bằng truy vấn purchase và đối soát quyền; xử lý pending, hủy thao tác, mất mạng, đã sở hữu, hết hạn, grace period/hold và refund/revoke. Tách tài khoản Google Play và tài khoản sync, xác định chính sách gắn quyền trước khi triển khai. Không dùng một Boolean prefs làm nguồn quyết định duy nhất.

Tham khảo chính thức đã mở: [tích hợp Billing](https://developer.android.com/google/play/billing/integrate), [xác minh và bảo vệ giao dịch](https://developer.android.com/google/play/billing/security). Cần Play Console, SKU riêng, backend và license testers của app mới; không sử dụng credential/ID thương mại của APK.

## Kế hoạch triển khai

Ước lượng sơ bộ cho một Android developer làm toàn thời gian, có thiết kế/nội dung và hỗ trợ backend; không phải cam kết lịch. Tổng khoảng 10–15 tuần, thay đổi theo độ phức tạp đồng bộ và mức tương đồng UI.

| Giai đoạn | Phạm vi và phụ thuộc | Đầu ra và nghiệm thu | Ước lượng |
|---|---|---|---|
| 0 | Chốt inventory, quy tắc lịch/streak/skip, giới hạn free, Figma, nội dung journey và nhận diện riêng | Spec màn hình/trạng thái, data schema, backlog; runtime audit APK còn thiếu | 3–5 ngày |
| 1 | Domain và Room: Habit, ScheduleVersion, Record, Reminder, Note; repository/use case/Koin; clock và zone có thể inject | CRUD lưu qua restart; lịch lặp và mục tiêu có unit tests; schema migration | 1–2 tuần |
| 2 | Today và create/edit, preset, ba loại habit, progress/undo/skip/archive/reset/delete | Luồng tạo → check-in → reopen đúng; transaction chống record trùng; xác nhận hành vi phá dữ liệu | 2 tuần |
| 3 | Reminder và timer, quyền, tiến độ khi background/process death | Không nhắc habit đã archive/xóa; timer không lệch do đếm tick; test múi giờ/reboot/quyền bị từ chối | 1–2 tuần |
| 4 | Calendar/history, stats/streak, notes/mood/draft và medals/share | Cùng một nguồn tính thống kê; test skipped/not-scheduled/negative và thay đổi schedule | 1–2 tuần |
| 5 | Journey catalog/detail/join/task/progress/restart/quit, settings mở rộng và hướng dẫn cá nhân hóa | Nội dung tự biên soạn; khôi phục hành trình qua restart; rule failure tách habit thông thường | 1–2 tuần |
| 6 | IAP, backend verification, entitlement và chặn quảng cáo cho premium; có thể chuẩn bị song song từ GĐ1 | Test Play sandbox: mua/pending/cancel/restore/refund/expiry; entitlement thống nhất toàn app | 1–2 tuần |
| 7 | Google sign-in, sync/restore, tombstone và conflict/versioning; phụ thuộc backend/account spec | Offline edits không mất khi merge; retry idempotent; đổi account không trộn dữ liệu; xóa được truyền đi | 1–2 tuần |
| 8 | Accessibility/RTL/locale, performance, privacy, artwork và release checks | Regression, lint/assemble, migration/instrumentation; app icon/onboarding/feature graphic sau khi tính năng hoàn tất | 1 tuần |

### Thiết kế kỹ thuật

- Presentation dưới ui/fragments theo feature, BaseFragment, ViewBinding, StateFlow/UiEffect và ListAdapter/DiffUtil.
- Domain gồm HabitRepository, CheckInHabitUseCase, ComputeDueHabitsUseCase, CalculateStreakUseCase, ObserveEntitlementUseCase, JoinJourneyUseCase; không phụ thuộc Android.
- Data gồm Room entity/DAO/mapper, reminder scheduler Android, Billing adapter, account/sync data source; Koin nối dependency.
- Lưu version lịch/mục tiêu để sửa hôm nay không viết lại lịch sử. Unique key habit + local date; chính sách ngày kết thúc, đổi múi giờ, ngày nghỉ phải có ví dụ nghiệm thu.
- Journey và habit dùng chung UI thành phần khi phù hợp, nhưng giữ quy tắc fail/restart riêng. Sync dùng stable IDs, update versions, tombstones; không chỉ so timestamp thiết bị.
- Giữ nguyên startup/consent/navigation và placement/event contracts đã có. Premium cần phối hợp eligibility cho mọi loại ad, kể cả splash/resume; thay đổi hợp đồng hiện hữu phải thống nhất trước.
- Nhắc việc chọn cơ chế theo mức chính xác thực sự cần; xử lý quyền và fallback thay vì mặc định đòi exact alarm. [Android alarm guidance](https://developer.android.com/develop/background-work/services/alarms).

### Kiểm chứng còn thiếu trước khi chốt parity

Chạy APK trên thiết bị kiểm thử được phép: chụp từng màn hình, tạo đủ ba loại habit, thử toàn bộ repeat/goal/skip/reset, xác định giới hạn free và rewarded, xem paywall theo quốc gia/tài khoản, kiểm tra sync và restore. Không mua thật nếu chưa có yêu cầu. Đối chiếu phiên bản Google Play và remote flags; không đảm bảo server còn cung cấp đầy đủ chức năng cho APK này.

## Bàn giao và kiểm tra

Chỉ thêm báo cáo này; không sửa source app và không commit. Thư mục apktool_mcp_server_workspace là output phân tích do công cụ tạo (~340 MB), không nên stage/phát hành cùng sản phẩm. Java Jadx và XAPK giải nén nằm ở /private/tmp/habit-apk-review, có thể mất sau dọn thư mục tạm.

Đã đọc source MainFragment/layout/navigation, Gradle, DI, mô hình APK, manifest/resources/smali và IAPActivity Java; kiểm tra git status trước/sau. Không chạy build/lint/unit test vì không thay đổi mã ứng dụng. Chưa xác nhận hoàn tất toàn bộ Jadx hoặc hành vi runtime.
