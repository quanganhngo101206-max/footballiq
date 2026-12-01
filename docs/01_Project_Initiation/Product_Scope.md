# PRODUCT SCOPE
## FOOTBALL IQ

**Document Version:** 0.6
**Document Status:** Draft – Awaiting Final Review
**Tài liệu liên quan:** Project Charter v1.4

### Lịch sử thay đổi

| Version | Nội dung |
|---|---|
| 0.1 | Bản nháp đầu tiên |
| 0.2 | Giải quyết mâu thuẫn F01–F09; quy định phiên bản phân tích AI; xác định dữ liệu tối thiểu cho phân tích AI; định nghĩa trạng thái dữ liệu cũ; chốt ngôn ngữ, quyền xem phân tích và cách kích hoạt AI; làm rõ F01, trạng thái trận đấu, F11; ghi rõ F08, F09, F10 là phạm vi mở rộng có điều kiện |
| 0.3 | Tách kích hoạt phân tích tối thiểu vào F06 để F06 không phụ thuộc F10; bổ sung quy định tạo tài khoản Admin và phân quyền mặc định; làm rõ sự kiện trận đấu là dữ liệu bổ sung, không bắt buộc; phân biệt không có sự kiện xảy ra và không có dữ liệu sự kiện; phân biệt database và cache trong F04; chuyển deliverables tài liệu ra khỏi phạm vi sản phẩm; bổ sung các điều chỉnh nhỏ F01, F02, F03, F05, F08, F11 |
| 0.4 | Chốt Home hiển thị toàn bộ trận trong phạm vi dữ liệu đã đồng bộ, không lọc theo đội theo dõi; ưu tiên trận đang diễn ra, sắp diễn ra trong 24 giờ và kết thúc trong 48 giờ; hoãn UC11/F09b khỏi MVP hiện tại |
| 0.5 | Hoãn F06/AI Analysis khỏi MVP; Home chỉ tập trung trận đấu; F10 chỉ quản trị trạng thái và thao tác đồng bộ; cập nhật quyền và tiêu chí nghiệm thu tương ứng |
| 0.6 | Mở rộng F02/F04/F07/F10 cho catalog nhiều giải/mùa do provider hỗ trợ; Admin chọn phạm vi đồng bộ để tránh gọi API hàng loạt; làm mới UI theo hướng responsive |

---

## 1. Mục đích tài liệu

Xác định chức năng thuộc MVP, Version 2 hoặc Version 3 và tiêu chí hoàn thành tương ứng.

Nguyên tắc chọn MVP:
1. Ưu tiên chức năng tạo giá trị sử dụng trực tiếp: lịch thi đấu, kết quả, chi tiết trận, đội bóng và theo dõi đội.
2. Phạm vi phải khả thi với một người phát triển, thời hạn mục tiêu 14 ngày và ngân sách mục tiêu 0 đồng.
3. Không đưa vào MVP tính năng phụ thuộc nguồn dữ liệu hoặc quyền sử dụng chưa được xác minh. Danh sách giải được giới hạn theo catalog và coverage thật của provider, không tuyên bố bao phủ mọi giải trên thế giới.
4. Tài khoản phải gắn với ít nhất một chức năng có ý nghĩa; F09a là chức năng gắn tài khoản được ưu tiên.
5. Các nền tảng độ tin cậy F04, F05, F11 không bị cắt.
6. Must không được phụ thuộc vào Should.
7. AI Analysis được hoãn khỏi MVP. Không tích hợp AI Provider, không tạo endpoint AI và không coi AI là điều kiện nghiệm thu MVP.

Mức ưu tiên dùng MoSCoW: **Must** (bắt buộc), **Should** (nên có, có điều kiện), **Could** (để sau).

## 2. Đánh giá từng phân hệ

| Phân hệ | Giá trị | Độ khó | Rủi ro dữ liệu | Quyết định đề xuất |
|---|---|---|---|---|
| MATCHES | Cao, là nền tảng thông tin cốt lõi | Trung bình | Phụ thuộc catalog, coverage và quyền Football API | **MVP (Must), nhiều giải/mùa theo catalog provider** |
| HOME | Trung bình | Thấp | Thấp | **MVP (Must), bản đơn giản, không cá nhân hóa** |
| TEAMS & PLAYERS | Trung bình | Trung bình | Thống kê cầu thủ có thể bị giới hạn | **TEAMS cơ bản: MVP có điều kiện (Should). PLAYERS: Version 2** |
| MY FOOTBALL | Trung bình | Thấp (bản tối thiểu) | Thấp | **Theo dõi đội bóng: MVP có điều kiện (Should, ưu tiên cao)** |
| ADMINISTRATION | Cần cho vận hành sản phẩm | Trung bình | Fair-use của API và cấu hình phạm vi đồng bộ | **Quản lý catalog/phạm vi sync tối thiểu: MVP (Must)** |
| ANALYSIS / AI | Có thể tạo khác biệt nếu dữ liệu và chất lượng đủ tốt | Trung bình–Cao | Phụ thuộc thống kê, quyền dữ liệu, chi phí và độ tin cậy đầu ra | **Deferred, không thuộc MVP; xem xét V2/V3** |
| DISCOVER | Trung bình | Cao | Cao: nguồn tin và bản quyền | **Version 3** |
| COMMUNITY | Cao về lâu dài | Cao: cần kiểm duyệt, báo cáo vi phạm, chống spam | Trung bình | **Version 2** |

Giải thích:
- MVP tập trung giải quyết nhu cầu tra cứu thông tin trận đấu và theo dõi đội bóng, thay vì cạnh tranh bằng nội dung phân tích AI khi chưa có lợi thế dữ liệu rõ ràng.
- AI Analysis không bị xóa khỏi định hướng sản phẩm dài hạn, nhưng được hoãn để tránh thêm phụ thuộc nhà cung cấp, chi phí, kiểm chứng nội dung và quyền sử dụng dữ liệu.
- DISCOVER và COMMUNITY lùi lại do rủi ro bản quyền và khối lượng vận hành.
- ADMINISTRATION chỉ làm phần tối thiểu cần cho việc theo dõi và kích hoạt đồng bộ dữ liệu.

## 3. Vai trò người dùng trong MVP

| Vai trò | Quyền trong MVP |
|---|---|
| Guest | Xem trang chủ, lịch thi đấu, kết quả, chi tiết trận và thông tin đội bóng thuộc phạm vi MVP |
| User | Mọi quyền của Guest, cộng thêm đăng nhập và theo dõi/bỏ theo dõi đội bóng nếu F09a được xác nhận |
| Admin | Mọi quyền của User, cộng thêm refresh catalog, chọn mùa đồng bộ, xem trạng thái và yêu cầu đồng bộ thủ công |
| Moderator | Chưa có trong MVP (Version 2, cùng COMMUNITY) |

Không có quyền xem/tạo/regenerate AI Analysis trong MVP vì chức năng này được hoãn. Quyền luôn được kiểm tra ở Backend. Người đăng ký mới mặc định có vai trò USER; tài khoản Admin được tạo bằng cấu hình backend an toàn, không qua đăng ký công khai.

## 4. AI Analysis – Deferred, không thuộc MVP

AI Analysis được giữ trong định hướng phát triển dài hạn nhưng không nằm trong phạm vi phát hành MVP hiện tại.

Lý do hoãn:
- Thông tin lịch thi đấu, tỷ số và kết quả cơ bản đã có thể được cung cấp bởi các nền tảng bóng đá hiện hữu; MVP cần hoàn thiện trải nghiệm tra cứu, theo dõi và độ tin cậy dữ liệu trước.
- Chất lượng phân tích phụ thuộc độ đầy đủ của thống kê, dữ liệu sự kiện và khả năng kiểm chứng nhận định.
- Tích hợp AI tạo thêm phụ thuộc về nhà cung cấp, hạn mức, chi phí, độ ổn định và quyền sử dụng dữ liệu đầu vào/đầu ra.
- Một người phát triển cần ưu tiên hoàn thành sản phẩm lõi có thể vận hành.

Quyết định phạm vi:
- Không gọi AI Provider trong MVP.
- Không có chức năng tạo, regenerate hoặc xem AI Analysis trong MVP.
- Không có endpoint AI thuộc F06 trong MVP.
- Home và Match Detail không phụ thuộc dữ liệu AI và phải hoạt động bình thường khi không có AI Analysis.
- UC09/F06 được đánh dấu DEFERRED; đặc tả AI hiện có chỉ là tài liệu tham khảo cho giai đoạn đánh giá lại sau MVP.
- Trước khi đưa AI trở lại roadmap triển khai, phải xác minh giá trị khác biệt, nguồn dữ liệu thống kê, quyền sử dụng dữ liệu, chi phí và cách đánh giá độ chính xác.

## 5. Danh sách chức năng MVP

| Mã | Chức năng | Vai trò | Ưu tiên | Ghi chú |
|---|---|---|---|---|
| F01 | Đăng ký, đăng nhập, đăng xuất bằng email | Guest, User | Must | Xem mục 5.1 |
| F02 | Duyệt lịch thi đấu và kết quả theo giải đấu, mùa giải và ngày trong catalog đã có dữ liệu | Guest, User | Must | Xem mục 5.2 |
| F03 | Xem chi tiết một trận đấu | Guest, User | Must | Xem mục 5.3 |
| F04 | Lưu catalog provider và đồng bộ dữ liệu của các CompetitionSeason được Admin bật vào database; quản lý nguồn, thời điểm và trạng thái | Hệ thống, Admin | Must | Mỗi SyncRun ứng với đúng một CompetitionSeason; xem mục 5.4 |
| F05 | Hiển thị độ mới của dữ liệu; xử lý và thông báo khi API lỗi | Guest, User | Must | Xem mục 5.5 |
| F06 | AI Analysis sau trận | — | Deferred | Không triển khai trong MVP; xem mục 4 |
| F07 | Trang chủ hiển thị các trận của giải/mùa đang chọn trong phạm vi dữ liệu đã đồng bộ, có ưu tiên theo trạng thái và thời gian | Guest, User | Must | Không có khối AI; không lọc trận theo đội đang theo dõi |
| F08 | Danh sách đội bóng và hồ sơ đội với các trận gần đây; chỉ hiển thị thông tin API thực sự cung cấp | Guest, User | Should | Phạm vi mở rộng có điều kiện |
| F09a | Theo dõi và bỏ theo dõi đội bóng, lưu theo tài khoản | User | Should, ưu tiên cao | Phạm vi mở rộng có điều kiện; không phụ thuộc F08 |
| F09b | Lọc trận đấu theo các đội đã theo dõi | User | Deferred | Hoãn khỏi MVP hiện tại; không ảnh hưởng Home hiển thị toàn bộ trận |
| F10 | Admin: làm mới catalog, chọn giải/mùa được đồng bộ, xem trạng thái và yêu cầu đồng bộ thủ công | Admin | Must | Phải tuân thủ fair-use; không quản lý AI |
| F11 | Yêu cầu phi chức năng cơ bản về bảo mật và log | Hệ thống | Must | Xem mục 6.3 |

**Phạm vi mở rộng có điều kiện:** F08 và F09a chỉ được xác nhận vào MVP sau khi Technical Research chứng minh API, thời gian và hosting đáp ứng. F10 thuộc phạm vi Must đã chốt để kiểm soát catalog và sync selection. F09b và F06 không thuộc MVP hiện tại.

Thứ tự cắt nếu thiếu thời gian: F08, F09a. F09b và F06 đã được hoãn. Nếu F09a không khả thi, phải xem xét lại lý do giữ F01 hoặc chọn chức năng gắn tài khoản khác.

Các chức năng Must (F01–F05, F07, F11) không bị cắt. Không có Must nào phụ thuộc F06 hoặc F10.

### 5.1. Quy định cho F01 và tài khoản Admin

- Email là định danh đăng nhập, không phân biệt chữ hoa/thường khi kiểm tra trùng.
- Kiểm tra định dạng email hợp lệ khi đăng ký.
- Người đăng ký mới mặc định có vai trò **USER**. Không cho phép người dùng tự chọn hoặc tự thay đổi vai trò ADMIN.
- Tài khoản Admin được tạo bằng cấu hình an toàn ở backend (ví dụ: script khởi tạo, seed data hoặc endpoint nội bộ không công khai). Không cung cấp chức năng đăng ký Admin công khai.
- MVP **chưa** có xác minh email và quên mật khẩu. Đây là giới hạn đã biết, sẽ bổ sung ở Version 2.

### 5.2. Hiển thị lịch thi đấu (F02)

- Thời gian hiển thị theo múi giờ Việt Nam (UTC+7).
- Người dùng có thể chọn giải đấu và mùa giải từ catalog đã lưu trong database; bộ lọc ngày hoạt động trong phạm vi giải/mùa đang chọn.
- Chỉ hiện các trận đã được đồng bộ vào database. Việc mở trang hoặc đổi bộ lọc không gọi Football API.
- Giải/mùa chưa được đồng bộ phải có thông báo rõ ràng, không giả là không có trận.
- Trạng thái tối thiểu: **Chưa diễn ra**, **Đang diễn ra**, **Đã kết thúc**, **Bị hoãn hoặc hủy** (nếu API hỗ trợ).
- Backend ánh xạ mã trạng thái của Football API sang các trạng thái hiển thị trên, không tự xây hệ thống trạng thái riêng.

### 5.3. Chi tiết trận đấu (F03)

- Hiển thị tỷ số, trạng thái, hai đội và thời gian thi đấu.
- Đội hình và sự kiện: hiển thị nếu API cung cấp. Nếu không, hiển thị rõ "không có dữ liệu" thay vì để trống hoặc ẩn phần đó.
- Không phân biệt "không có sự kiện xảy ra" và "API không cung cấp sự kiện" trên giao diện người dùng; chỉ hiển thị những gì có.

### 5.4. Đồng bộ và lưu dữ liệu (F04)

Database là nơi lưu trữ dữ liệu có quản lý. Cache là lớp hỗ trợ tăng hiệu năng và giảm số lần truy vấn. Hai thứ có mục đích khác nhau.

- Dữ liệu từ Football API được lưu vào **database**, kèm nguồn, thời điểm cập nhật và trạng thái.
- Catalog Competition/CompetitionSeason được lấy từ provider và lưu trong database; catalog không đồng nghĩa mọi mùa có coverage trận đấu.
- Admin chọn từng CompetitionSeason được phép đồng bộ. Một lần SyncRun chỉ gắn với một CompetitionSeason; scheduler chạy qua các mục đã bật có kiểm soát tần suất.
- Không mặc định đồng bộ toàn bộ catalog hoặc lặp lại mọi giải mỗi 30 giây. Khi gặp rate limit, xử lý theo phản hồi provider và giữ dữ liệu cũ.
- **Cache** được dùng để giảm số lần truy vấn API và database, không phải nơi lưu trữ chính.
- Không gọi API mỗi lần người dùng xem; dùng lại dữ liệu đã lưu trong database.
- Không vượt giới hạn request của API.

### 5.5. Trạng thái độ mới của dữ liệu (F05)

Không dùng một ngưỡng chung cho mọi loại dữ liệu. MVP phân biệt ba trạng thái:

1. **Còn trong thời hạn cập nhật dự kiến.**
2. **Quá thời hạn cập nhật dự kiến** → hiển thị nhãn "dữ liệu cũ".
3. **Không thể xác định trạng thái cập nhật** → không tự động gắn nhãn là mới; hiển thị thông báo không xác định được.

Khi API lỗi, hệ thống vẫn hiển thị dữ liệu đã lưu kèm nhãn "dữ liệu cũ" và thời điểm cập nhật gần nhất; không hiển thị dữ liệu cũ như dữ liệu trực tiếp.

Ngưỡng cụ thể theo từng loại dữ liệu sẽ được quyết định sau Technical Research, dựa trên khả năng đồng bộ và giới hạn request của API.

## 6. Tiêu chí hoàn thành (Definition of Done)

### 6.1. Điều kiện chung cho mọi chức năng
- Chạy đúng trên môi trường deploy, không chỉ trên máy cá nhân.
- Home, Matches và Admin dùng được ở viewport rộng 360px, 768px và 1280px; không tràn ngang toàn trang. Bảng dữ liệu được phép cuộn ngang bên trong vùng bảng.
- Có xử lý lỗi và thông báo rõ ràng cho người dùng.
- Có kiểm tra phân quyền ở backend nếu chức năng yêu cầu đăng nhập.
- Đã kiểm thử các luồng chính và các trường hợp lỗi thường gặp.
- Không có khóa API hoặc mật khẩu trong mã nguồn.

### 6.2. Tiêu chí nghiệm thu theo chức năng

| Mã | Tiêu chí nghiệm thu |
|---|---|
| F01 | Đăng ký với email chưa tồn tại thành công; email không đúng định dạng bị từ chối; email trùng (không phân biệt hoa/thường) bị từ chối; sai mật khẩu bị từ chối; mật khẩu được lưu dưới dạng băm; người dùng đăng ký mới có vai trò USER; chức năng yêu cầu đăng nhập chặn Guest; tài liệu ghi rõ chưa có xác minh email và quên mật khẩu |
| F02 | Chọn được giải/mùa trong catalog đã lưu; xem được các trận đã đồng bộ và lọc theo ngày; hiển thị đúng trạng thái; thời gian UTC+7 khi provider có giờ, chỉ hiển thị ngày khi chưa có giờ; chưa đồng bộ thì báo rõ; danh sách dùng được trên mobile |
| F03 | Hiển thị tỷ số, trạng thái, hai đội, thời gian hoặc ngày nếu chưa có giờ; đội hình và sự kiện hiển thị nếu có, nếu không hiển thị rõ "không có dữ liệu" |
| F04 | Catalog được lưu trong database; Admin bật/tắt từng CompetitionSeason cho sync; mỗi SyncRun gắn một season; dữ liệu trận lưu kèm nguồn/thời điểm/trạng thái; không gọi API mỗi lần xem; tuân thủ fair-use; cache và database dùng đúng vai trò |
| F05 | Mỗi dữ liệu hiển thị thuộc một trong ba trạng thái ở mục 5.5; khi API lỗi, hệ thống hiển thị dữ liệu đã lưu kèm nhãn và thời điểm cập nhật gần nhất; trạng thái không xác định không được gắn nhãn là mới |
| F06 | Không triển khai trong MVP; không có endpoint, giao diện hoặc lời gọi AI Provider. Các màn hình MVP không phụ thuộc F06 |
| F07 | Hiển thị trận thuộc giải/mùa đã chọn, trong phạm vi dữ liệu đã đồng bộ; không lọc theo đội đang theo dõi; giữ quy tắc ưu tiên live, kickoff 24 giờ tới, kết thúc 48 giờ gần nhất; không phụ thuộc AI |
| F09a | User theo dõi và bỏ theo dõi được một đội; không theo dõi trùng một đội; danh sách đội theo dõi lưu theo tài khoản và còn nguyên sau đăng xuất, đăng nhập lại; Guest không dùng được; User có thể theo dõi từ danh sách trận hoặc chi tiết trận mà không cần F08 |
| F09b | Lọc đúng các trận có ít nhất một đội đang được theo dõi; không có đội theo dõi thì hiển thị thông báo phù hợp |
| F10 | Chỉ Admin truy cập được; xem và làm mới catalog; bật/tắt CompetitionSeason cần đồng bộ; xem trạng thái và yêu cầu sync thủ công; mỗi lượt chạy đúng một season; không có chức năng AI |
| F11 | Xem các yêu cầu bảo mật dưới đây |

### 6.3. Yêu cầu bảo mật cho F11

- Người đăng ký mới mặc định có vai trò USER; không cho phép tự đặt hoặc thay đổi vai trò ADMIN.
- Tài khoản Admin được tạo bằng cấu hình backend an toàn, không qua đăng ký công khai.
- User không truy cập được API hoặc trang quản trị dành riêng cho Admin.
- Backend tự kiểm tra quyền ở mọi endpoint nhạy cảm; không tin dữ liệu phân quyền do frontend gửi lên.
- Ẩn nút Admin trên giao diện không được coi là biện pháp bảo mật.
- Thông báo lỗi không trả về thông tin nhạy cảm (chi tiết hệ thống, câu truy vấn, khóa API).
- Mật khẩu không lưu dạng văn bản thuần.
- Khóa API nằm ở biến môi trường, không đưa lên GitHub.
- Lỗi được ghi log.

## 7. Version 2

Chức năng sản phẩm dự kiến:
- Cá nhân hóa trang chủ (kết hợp nội dung theo sở thích và tin tức rộng, không chỉ hiển thị thứ người dùng đã quan tâm).
- PLAYERS: hồ sơ và thống kê cầu thủ.
- Hệ thống đánh giá cầu thủ: Match Rating, Form Rating, Overall Rating, lịch sử điểm và biểu đồ.
- Phân tích phong độ đội bóng.
- AI theo yêu cầu người dùng (reactive) với giới hạn lượt dùng.
- Xác minh email, quên mật khẩu.
- COMMUNITY: bài viết, bình luận, báo cáo vi phạm; Moderator và Moderation AI.
- Tích hợp thêm provider dữ liệu nếu cần mở rộng coverage.
- MY FOOTBALL đầy đủ: lưu bài, lịch sử.

## 8. Version 3

Chức năng sản phẩm dự kiến:
- DISCOVER: tin tức, phỏng vấn, bài phân tích (cần xác minh quyền sử dụng nguồn).
- Dự đoán kết quả và đội hình.
- Community Rating và phân tích chênh lệch giữa AI và cộng đồng.
- Recommendation AI.
- Cập nhật phân tích chủ động (proactive), phát hiện thay đổi phong độ.
- Tự động tạo phân tích theo lịch.

## 9. Ngoài phạm vi

Giữ nguyên danh sách Out of Scope trong Project Charter v1.4.

## 10. Quyết định sản phẩm

### 10.1. Đã chốt

| Vấn đề | Quyết định |
|---|---|
| Phạm vi AI Analysis | **Deferred, không thuộc MVP.** Không tích hợp AI Provider và không xây endpoint AI trong MVP |
| Home | Hiển thị trận đấu trong phạm vi dữ liệu đã đồng bộ; không có khối AI và không cá nhân hóa trong MVP |
| Admin | Làm mới catalog thủ công, chọn CompetitionSeason cần sync, xem trạng thái và yêu cầu đồng bộ; không quản lý AI |
| Catalog refresh | Chỉ Admin chủ động làm mới; không gọi provider theo lượt xem trang |
| Phân quyền mặc định khi đăng ký | Người đăng ký mới mặc định có vai trò **USER**. Tài khoản Admin không tạo qua đăng ký công khai |
| Ngôn ngữ giao diện | Tiếng Việt; tên đội bóng, cầu thủ, giải đấu giữ tên chính thức quốc tế |

### 10.2. Còn mở

| Vấn đề | Cách xử lý |
|---|---|
| Ngưỡng "quá thời hạn cập nhật" cho từng loại dữ liệu | Quyết định sau khi biết khả năng đồng bộ và giới hạn request |
| Có giữ F08, F09a trong MVP không | Xác nhận theo khả năng API, thời gian và hosting; ưu tiên F09a để có chức năng gắn tài khoản |
| Điều kiện đưa AI Analysis trở lại roadmap | Đánh giá sau MVP dựa trên giá trị khác biệt, dữ liệu thống kê, quyền sử dụng, chi phí và khả năng kiểm chứng |

## 11. Điều kiện chuyển sang bước tiếp theo

1. Project Owner xác nhận các quyết định ở mục 10.1.
2. Reviewer review lần cuối Version 0.6.
3. Sau khi duyệt, chuyển sang Business Requirements và Use Case rút gọn, song song với Technical Research.