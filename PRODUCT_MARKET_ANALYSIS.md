# Phân Tích Sản Phẩm, Thị Trường & Chiến Lược Monetization — Habit Tracker

## 1. Tổng quan sản phẩm & Các tính năng chính hiện tại

Dựa trên mã nguồn hiện tại của dự án (`app/src/main/java/com/example/base/ui/fragments/habit/`), sản phẩm **Habit Tracker** được xây dựng theo kiến trúc **Android XML / ViewBinding** (hướng tới MVVM + Clean Architecture với Koin, Room/Local JSON, Coroutines/Flow) và bao gồm các nhóm tính năng chính sau:

1. **Startup & Onboarding (`splash`, `onboarding`, `tutorial`)**
   - `Splash`: Kiểm tra Remote Config, UMP Consent và hiển thị Interstitial Ad trước khi điều hướng.
   - `Intro / Onboarding`: Giới thiệu ứng dụng, chọn thói quen mẫu ban đầu và hướng dẫn sử dụng lần đầu.
2. **Màn hình Today (`today`)**
   - Hiển thị danh sách thói quen theo ngày, cho phép check-in / hoàn thành thói quen trong ngày.
3. **Tạo & Quản lý Thói quen (`create`, `catalog`, `editor`, `appearance`)**
   - Tạo thói quen mới từ đầu hoặc chọn từ danh mục mẫu (`catalog`).
   - Chỉnh sửa thông tin, lịch lặp lại (`repeat`), khung thời gian trong ngày (`time periods`), icon và giao diện hiển thị (`appearance`).
4. **Chi tiết & Ghi chú (`detail`, `record`)**
   - Xem chi tiết từng thói quen, ghi chú (`notes`) và hộp thoại ghi nhận tiến độ (`record`).
5. **Journey (`journey`)**
   - Danh sách các hành trình thói quen có sẵn, màn hình giới thiệu và chi tiết từng hành trình.
6. **Lịch sử & Thống kê (`history`)**
   - Xem lịch sử thực hiện theo lịch (`calendar`), danh sách thói quen và thành tựu (`achievements`).
7. **Cá nhân & Cài đặt (`profile`, `settings`, `language`)**
   - Tab `Me`: Cài đặt chung, thông báo nhắc nhở (`ReminderScheduler`), khung thời gian, ngôn ngữ, sao lưu (`backup`), phản hồi/đánh giá app và mục **Go Premium** (hiện tại đang mô phỏng IAP local để Remove Ads).
8. **Hệ thống Ads & Billing (`ads`, `ads-nextgen`, `ads-switch`, `billing`)**
   - Hỗ trợ đa mạng quảng cáo (AdMob, AppLovin, InMobi, IronSource, Liftoff, Meta, Unity) và module `billing`.

---

## 2. Nghiên cứu thị trường & Insight ngành

### 2.1. Dữ liệu từ Research & Screenshot (`insight/`)
Qua quá trình research các từ khóa: **Habit Tracker, Note, Daily Task, Habit, Todo List, ...** và đối chiếu dữ liệu thị trường thực tế (ảnh chụp trong `insight/Screenshot 2026-12-24 at 18.48.10.png`):

- **Volume thị trường khá bé:** Ngay cả các app đứng top đầu (nhiều app đã tồn tại 5–12 năm như *Loop Habit Tracker*, *Habit Tracker Unlimited*, *Habitify*, *Quitzilla*) cũng chỉ đạt khoảng **1.000 – 3.000 lượt tải/ngày**. Phần lớn các app còn lại chỉ dao động **150 – 800 lượt tải/ngày**.
- **Gần như không có app mới bứt phá:** Đa số app có lượng tải ổn định đều là app lâu năm (2–12 năm), rất ít app mới phát hành trong vài tháng gần đây có thể chen chân vào top.
- **Ít bên đẩy Ads mạnh → Ít cạnh tranh → Khó tìm Creative Win → CPI có thể đắt:**
  - Vì thị trường ngách này có trần doanh thu/lượt tải không quá lớn, các studio lớn ít đổ ngân sách UA (User Acquisition) ồ ạt.
  - Hệ quả là thư viện quảng cáo (Ad Library) trên thị trường rất ít mẫu creative mới hoặc đã được kiểm chứng (proven creative).
  - Khi chạy UA, team sẽ **khó tìm được creative win** để scale, dẫn đến **CPI (Cost Per Install) có thể bị đẩy lên cao** so với giá trị vòng đời người dùng (LTV) mang lại.

### 2.2. Đánh giá rủi ro thị trường
- Nếu chỉ làm một app Habit Tracker thuần túy, tính năng đơn giản (chỉ để Note / check-in) thì **khó cạnh tranh organic** với các app miễn phí lâu năm (như *Loop Habit Tracker* không quảng cáo) và **khó hòa vốn UA** nếu chạy ads trả phí với CPI cao.

---

## 3. Phân tích đối thủ trên Google Play & Kế hoạch tính năng (User-Centric + IAP)

### 3.1. Nhìn từ các app trên Google Play (trong `insight/`)
- **Nhóm miễn phí / lâu năm (*Loop Habit Tracker*, *Habit Tracker Unlimited*):** Tập trung vào sự tối giản, ổn định, không/ít quảng cáo → giữ chân user bằng thói quen sử dụng hàng ngày, nhưng không phải mẫu hình để học hỏi về tối ưu doanh thu.
- **Nhóm có doanh thu IAP tốt (*HelloHabit*, *Pixelio*, *Habitify*, *Routinery*, *stoic.*):**
  - *HelloHabit* (~$5K/tháng), *Pixelio* (~$20K/tháng), *Routinery*, *stoic.* không chỉ dừng ở việc "tick vào ô vuông", mà đánh vào **tâm lý muốn kiểm soát bản thân, kỷ luật, chữa lành hoặc gamification**.

### 3.2. Đặt mình vào vị trí User: User thực sự cần gì?
Khi tải một app Habit / Daily Task / Note, user thường không chỉ cần một cái danh sách để ghi chú. Họ cần:
1. **Giảm ma sát khi bắt đầu:** Mở app lên là biết hôm nay phải làm gì ngay, không phải thiết lập quá phức tạp.
2. **Động lực duy trì (Retention):** Có chuỗi ngày liên tiếp (Streak), biểu đồ trực quan, cảm giác "mất chuỗi sẽ tiếc" hoặc phần thưởng tinh thần (Gamification).
3. **Nhắc nhở đúng lúc:** Notification thông minh theo khung giờ (Sáng / Chiều / Tối) để không bị quên.
4. **Tính cá nhân hóa & Ghi chép cảm xúc:** Không chỉ check-in xong là hết, mà muốn ghi lại lý do, cảm xúc, nhật ký ngắn (Note/Journal) gắn với thói quen đó.

### 3.3. Danh sách tính năng & Hướng khai thác IAP tiềm năng
Để có cơ sở thử nghiệm IAP (ngoài Remove Ads), có thể cân nhắc các tính năng sau:
1. **Remove Ads (Cơ bản):** Loại bỏ toàn bộ quảng cáo banner/interstitial/app open.
2. **Giới hạn số lượng Habit tạo mới (Free vs Pro):** Ví dụ Free chỉ cho tạo tối đa 3–5 habit đang hoạt động; muốn tạo không giới hạn thì mở khóa Pro.
3. **Khóa tính năng Journey (Hành trình có hướng dẫn):** Các gói hành trình chuyên sâu (ví dụ: *7 ngày ngủ sớm*, *21 ngày đọc sách*, *30 ngày cai nghiện điện thoại*) đặt làm nội dung trả phí hoặc mở khóa từng phần.
4. **Thống kê & Biểu đồ nâng cao (Advanced Analytics):** Báo cáo chi tiết theo tháng/năm, tỷ lệ hoàn thành theo từng khung giờ, xuất dữ liệu.
5. **Tùy biến giao diện & Backup:** Mở khóa bộ icon/theme đặc biệt, đồng bộ/sao lưu dữ liệu đám mây.

---

## 4. Chiến lược khai thác Ads (2 Hướng triển khai)

Dựa trên kinh nghiệm từ các dòng app ghi chú (*Diary, Note*) — vốn có chỉ số **Retention Rate (RR), Time Spent và Session** khá tốt — chiến lược Ads sẽ đi theo 2 giai đoạn rõ ràng:

### Hướng 1: Đánh vào D7 (Ưu tiên trải nghiệm & đo lường chỉ số gốc)
- **Cách làm:**
  - Giai đoạn đầu **hiển thị rất ít Ads** (chỉ giữ các vị trí cơ bản, không gây khó chịu).
  - Đẩy một lượng user vừa đủ vào app để đo đếm chính xác các chỉ số tự nhiên: **RR (D1, D3, D7), Time in app, Session/day**.
- **Điều kiện đi tiếp:**
  - Nếu app **đánh được D7 tốt** (RR và tần suất quay lại cao như kỳ vọng của dòng Note/Diary) → Tiếp tục triển khai các ý tưởng tối ưu sản phẩm, giữ chân user và khai thác LTV dài hạn dựa trên dữ liệu thực tế.

### Hướng 2: Backup sang D0 (Nếu không đánh được D7)
- **Cách làm:**
  - Nếu chỉ số D7 không đạt kỳ vọng (user rơi rụng sớm, không tạo được thói quen quay lại) → Chuyển hướng sang **tối ưu doanh thu ngay từ D0**.
  - **Tăng Ads ở các luồng ngoài:** Bổ sung thêm các kịch bản và màn hình mở đầu trước khi vào màn hình chính, ví dụ:
    `Splash → Language → Intro → Surface → ...`
  - Mục tiêu là tối đa hóa **Impression & Revenue ngay trong phiên đầu tiên (D0)** để bù đắp chi phí UA.

---

## 5. Đánh giá hiện trạng sản phẩm & Hướng đi tiếp theo

### 5.1. Đánh giá thực tế sản phẩm hiện tại
- Hiện tại, cốt lõi của sản phẩm **chủ yếu vẫn là Note / check-in đơn giản**.
- Các tính năng phụ khác (như *Journey*, *Achievements*, *History*) tuy đã có trong khung ứng dụng nhưng **cảm giác mang lại khá ít tác dụng thực tế cho user**, chưa đủ sức tạo động lực mạnh để user gắn bó lâu dài hoặc sẵn sàng chi tiền.
- **Về IAP:**
  - Hiện tại IAP mới chỉ dừng ở **Remove Ads**. Có thể mở rộng thêm bằng cách **khóa tính năng Journey** và **giới hạn số lượng Habit thêm hàng ngày**.
  - Tuy nhiên, thực tế trên thị trường, **dòng app Habit/Note đơn giản gần như không phát sinh nhiều IAP**. Do đó, việc triển khai IAP cho app ở thời điểm hiện tại **chưa thực sự khả quan**.

### 5.2. Việc cần làm ngay
1. **Gắn Tracking đầy đủ:** Đặt event tracking chi tiết cho từng màn hình và hành động cốt lõi (tạo habit, check-in, viết note, mở Journey, bấm Go Premium) để có số liệu thực tế thay vì cảm tính.
2. **Chạy test user giai đoạn 1 (Ít Ads):** Đo RR D1/D7, Session, Time Spent và tỷ lệ tương tác với từng tính năng (đặc biệt là Note vs Journey).
3. **Ra quyết định dựa trên số liệu:**
   - Nếu D7 tốt → Tối ưu sâu vào trải nghiệm Note/Habit và thử nghiệm khóa tính năng IAP (Journey, giới hạn Habit).
   - Nếu D7 yếu → Kích hoạt phương án **Backup D0** (mở rộng luồng `Splash → Language → Intro → Surface` và tăng mật độ Ads hợp lý).
