# PROJECT CHARTER
## FOOTBALL IQ

**Document Version:** 1.4
**Project Status:** Initiation
**Project Type:** Personal Software Development Project (hướng tới sản phẩm thật)
**Document Status:** Draft – Awaiting Review

### Lịch sử thay đổi

| Version | Nội dung |
|---|---|
| 1.0 | Bản nháp đầu tiên |
| 1.1 | Bổ sung Project Purpose, mục tiêu đo lường được, ràng buộc cụ thể (thời gian, ngân sách), Assumptions, Dependencies, Milestones; mở rộng bảng rủi ro; làm rõ vai trò và Deliverables |
| 1.2 | Ghi rõ 14 ngày là thời hạn mục tiêu; phân biệt ngân sách 0 đồng là mục tiêu với khả năng thực hiện (cần xác minh); đồng bộ tiêu chí nghiệm thu với phạm vi MVP; đánh dấu loại phân tích AI đầu tiên chờ chốt ở Product Scope; sửa tên Reviewer |
| 1.3 | Điều chỉnh định hướng MVP: hoãn AI Analysis khỏi MVP; tập trung vào thông tin trận đấu, đội bóng, theo dõi đội, chất lượng dữ liệu và quản trị đồng bộ |
| 1.4 | Mở rộng MVP để duyệt catalog giải/mùa do Football API hỗ trợ; Admin chọn phạm vi đồng bộ; làm mới giao diện responsive; không cam kết bao phủ mọi giải trên thế giới |

---

## 1. Project Overview

### 1.1. Project Name

FOOTBALL IQ

### 1.2. Project Description

FOOTBALL IQ là nền tảng bóng đá tích hợp thông tin, phân tích chuyên sâu bằng AI và cộng đồng thảo luận trong một trải nghiệm cá nhân hóa.

Hệ thống cung cấp thông tin về giải đấu, đội bóng, cầu thủ, trận đấu và tin tức bóng đá. Đồng thời, nền tảng sử dụng AI để phân tích dữ liệu, đánh giá phong độ, đưa ra nhận định và giúp người hâm mộ hiểu sâu hơn về bóng đá.

### 1.3. Project Purpose

Mục đích của dự án là xây dựng một **sản phẩm thật** có thể đưa cho người dùng thật sử dụng, không chỉ là đồ án hay bản trình diễn.

Điều này kéo theo các yêu cầu:
- Dữ liệu hiển thị phải đúng nguồn, đúng thời điểm và có trạng thái rõ ràng.
- Phải tuân thủ quyền sử dụng dữ liệu và nội dung từ nguồn bên ngoài.
- Phải đủ ổn định và bảo mật ở mức cơ bản để mở cho người dùng bên ngoài.
- Phải có khả năng mở rộng sau MVP.

### 1.4. Định hướng giá trị xuyên suốt

Điểm khác biệt của FOOTBALL IQ không phải là có nhiều thông tin hơn các website khác, mà là giúp người dùng **hiểu**:
- Điều gì đã xảy ra trong trận đấu?
- Tại sao một đội bóng thắng hoặc thua?
- Một cầu thủ đã thi đấu tốt đến mức nào?
- Phong độ của cầu thủ và đội bóng đang thay đổi ra sao?
- Những chuyên gia và người hâm mộ khác đánh giá vấn đề đó thế nào?

## 2. Project Background

### 2.1. Background

Thông tin bóng đá hiện được phân tán trên nhiều nền tảng. Người hâm mộ thường phải truy cập nhiều website hoặc ứng dụng để theo dõi lịch thi đấu, kết quả, tin tức, thống kê, bài phân tích và thảo luận với cộng đồng.

Ngoài ra, số liệu thống kê chưa chắc giúp người dùng hiểu được nguyên nhân đằng sau phong độ hoặc màn trình diễn của một cầu thủ.

### 2.2. Problem Statement

- Thông tin bóng đá bị phân tán trên nhiều nền tảng.
- Người dùng khó kết nối dữ liệu thống kê với phân tích chuyên môn.
- Thiếu một không gian kết hợp thông tin, phân tích và thảo luận.
- Nội dung chưa được cá nhân hóa theo sở thích của từng người dùng.

## 3. Project Objectives

### 3.1. Mục tiêu dài hạn

1. Xây dựng nền tảng cung cấp thông tin bóng đá tập trung.
2. Cung cấp dữ liệu về giải đấu, đội bóng, cầu thủ và trận đấu.
3. Phát triển các tính năng phân tích dữ liệu, bao gồm AI nếu chứng minh được giá trị và có nguồn dữ liệu phù hợp (sau MVP).
4. Xây dựng cộng đồng để người dùng chia sẻ và thảo luận.
5. Cá nhân hóa nội dung dựa trên sở thích và hành vi người dùng.
6. Xây dựng hệ thống có khả năng mở rộng thêm giải đấu, dữ liệu và tính năng.

### 3.2. Mục tiêu MVP (đo lường được)

Các chỉ số dưới đây là giá trị đề xuất và sẽ được chốt chính thức trong Product Scope.

| # | Mục tiêu | Tiêu chí kiểm chứng |
|---|---|---|
| O1 | Hoàn thành MVP theo thời hạn mục tiêu | Bản chạy được trên môi trường deploy sau khoảng 14 ngày (thời hạn mục tiêu, không phải cam kết cố định) |
| O2 | Hiển thị dữ liệu bóng đá thật | Có lịch thi đấu và kết quả của ít nhất 1 giải đấu, lấy từ API thật |
| O3 | Dữ liệu minh bạch | Mỗi dữ liệu có nguồn và thời điểm cập nhật; khi API lỗi, hệ thống hiển thị rõ dữ liệu cũ, không giả làm dữ liệu trực tiếp |
| O4 | Có chức năng gắn với tài khoản | User có thể theo dõi và bỏ theo dõi đội bóng; dữ liệu theo dõi được lưu theo tài khoản và tồn tại sau khi đăng nhập lại (nếu F09a được giữ trong MVP) |
| O5 | Có tài khoản người dùng | Đăng ký, đăng nhập, phân quyền cơ bản hoạt động |
| O6 | Chi phí vận hành | Mục tiêu 0 đồng trong giai đoạn MVP (khả năng đạt được sẽ được xác minh trong Technical Research) |

## 4. Target Users

### 4.1. Primary Users

Người hâm mộ bóng đá thích phân tích: quan tâm đến thống kê, hiệu suất cầu thủ, chiến thuật, phong độ và nhận định chuyên môn.

### 4.2. Secondary Users

- Người theo dõi tin tức và kết quả bóng đá.
- Người hâm mộ một đội bóng hoặc cầu thủ cụ thể.
- Người thích dự đoán trận đấu.
- Người thích thảo luận và chia sẻ nhận định.

### 4.3. System Administrators and Moderators

- Quản lý tài khoản và quyền truy cập.
- Quản lý nội dung cộng đồng và xử lý báo cáo vi phạm.
- Theo dõi hoạt động hệ thống, chất lượng dữ liệu và trạng thái đồng bộ.

## 5. Project Value

| Value | Description |
|---|---|
| Information | Tập trung thông tin bóng đá |
| Analysis | Phân tích dữ liệu và hiệu suất |
| AI Intelligence | Hỗ trợ phân tích, đánh giá và dự đoán |
| Personalization | Cá nhân hóa nội dung theo sở thích và hành vi |
| Community | Kết nối người hâm mộ |

## 6. Project Scope

### 6.1. In Scope – Phạm vi dài hạn

Sản phẩm gồm 8 phân hệ định hướng:

| Phân hệ | Chức năng định hướng |
|---|---|
| HOME | Trang chủ cá nhân hóa |
| DISCOVER | Tin tức, bài viết, phỏng vấn |
| MATCHES | Lịch thi đấu, kết quả, thông tin trận đấu |
| ANALYSIS | Phân tích cầu thủ, đội bóng, trận đấu |
| TEAMS & PLAYERS | Hồ sơ và thống kê |
| COMMUNITY | Bài viết, bình luận, đánh giá |
| MY FOOTBALL | Theo dõi, lưu bài, lịch sử, nội dung cá nhân |
| ADMINISTRATION | Quản trị hệ thống và quản lý đồng bộ dữ liệu |

Đây là phạm vi tổng thể, **chưa phải danh sách chức năng MVP**. MVP sẽ được chốt trong Product Scope.

### 6.2. Định hướng MVP (đã điều chỉnh theo Product Scope)

Với thời hạn khoảng 2 tuần, ngân sách 0 đồng và một người phát triển, MVP chỉ nên là một lát cắt mỏng nhưng có giá trị sử dụng:
- Tài khoản người dùng cơ bản.
- MATCHES cho các giải đấu và mùa giải mà Football API cung cấp trong catalog; Admin chủ động chọn giải/mùa cần đồng bộ. Coverage thực tế, quyền lưu trữ và quyền hiển thị phải được xác minh theo từng nguồn/mùa.
- Giao diện responsive, có bộ chọn giải đấu/mùa giải và trạng thái rỗng rõ ràng khi chưa có dữ liệu đồng bộ.
- TEAMS chỉ được giữ trong MVP nếu Product Scope xác định được chức năng và tiêu chí nghiệm thu tương ứng; nếu không sẽ bỏ khỏi MVP.
- Không triển khai AI Analysis trong MVP. AI Analysis được hoãn sang phiên bản sau để tránh phụ thuộc thêm vào nhà cung cấp, hạn mức, chất lượng đầu ra và quyền sử dụng dữ liệu.

Các phần còn lại (Community, Personalization, đánh giá cầu thủ đầy đủ, tin tức, dự đoán) thuộc Version 2 trở đi.

### 6.3. Out of Scope

- Cá cược và cung cấp khuyến nghị đặt cược.
- Giao dịch tài chính liên quan đến bóng đá.
- Xây dựng mô hình AI từ đầu.
- Phát triển ứng dụng di động native trong giai đoạn đầu.
- Cam kết bao phủ mọi giải bóng đá trên thế giới; sản phẩm chỉ có thể cung cấp giải đấu có trong catalog và coverage của nhà cung cấp dữ liệu.
- Microservices (dùng Modular Monolith).

## 7. Project Constraints

| Ràng buộc | Chi tiết |
|---|---|
| Nhân sự | 1 người, kiêm Project Owner và Developer |
| Thời gian | Thời hạn mục tiêu khoảng 14 ngày cho MVP (bao gồm phân tích rút gọn, phát triển, kiểm thử, deploy). Đây là mục tiêu thử thách, không phải cam kết chắc chắn. Nếu Technical Research cho thấy API hoặc hosting không đáp ứng, phải điều chỉnh phạm vi MVP hoặc thời gian |
| Ngân sách | Mục tiêu 0 đồng: ưu tiên gói miễn phí của Football API và hosting; không phụ thuộc nhà cung cấp AI trong MVP. Việc có thể vận hành với 0 đồng hay không là kết quả cần được xác minh trong Technical Research |
| Dữ liệu | Phụ thuộc giới hạn request, phạm vi giải đấu và điều khoản của gói miễn phí |
| AI | Phụ thuộc hạn mức miễn phí và giới hạn của nhà cung cấp |
| Chất lượng phân tích | Phụ thuộc chất lượng và độ đầy đủ của dữ liệu đầu vào |
| Pháp lý | Phải tuân thủ quyền sử dụng, lưu trữ và hiển thị dữ liệu, nội dung từ nguồn bên ngoài |

**Hệ quả:** mức độ tài liệu trong giai đoạn MVP là **rút gọn** (chỉ những tài liệu cần thiết để code có lý do và có thể kiểm thử). Các tài liệu đầy đủ theo lộ trình sẽ bổ sung dần cho Version 2.

## 8. Assumptions

- Có ít nhất một Football API có gói miễn phí đáp ứng lịch thi đấu và kết quả cho 1 giải đấu lớn.
- Có ít nhất một nhà cung cấp AI có gói miễn phí đủ dùng cho 1 loại phân tích ở quy mô nhỏ.
- Có nền tảng hosting miễn phí đủ để chạy ứng dụng Spring Boot và cơ sở dữ liệu ở quy mô MVP.
- Người phát triển có thể dành thời gian liên tục trong 2 tuần.
- Các điều khoản gói miễn phí cho phép lưu trữ và hiển thị dữ liệu trên sản phẩm công khai (cần xác minh trong Technical Research).

Toàn bộ các giả định trên chưa được kiểm chứng và sẽ được xác minh trong giai đoạn Technical Research trước khi chốt MVP.

## 9. Dependencies

| Dependency | Mô tả |
|---|---|
| Football API | Nguồn lịch thi đấu, kết quả, đội hình, thống kê |
| AI Provider API | Nguồn xử lý phân tích |
| Hosting và Database | Môi trường chạy sản phẩm thật (SQL Server hoặc phương án thay thế nếu hosting miễn phí không hỗ trợ) |
| GitHub | Quản lý mã nguồn |

## 10. Initial Technology Direction

| Component | Proposed Technology |
|---|---|
| Backend | Java 17, Spring Boot |
| Architecture | Modular Monolith |
| Frontend | HTML, CSS, Bootstrap, JavaScript, Fetch API |
| Database | Microsoft SQL Server |
| ORM | Spring Data JPA, Hibernate |
| Security | Spring Security |
| AI Integration | External AI API (gọi bằng Java HTTP Client trước, cân nhắc Spring AI sau) |
| Football Data | External Football API |
| Data Visualization | Chart.js |
| API Testing | Postman |
| Version Control | Git, GitHub |
| IDE | IntelliJ IDEA |

Đây là định hướng ban đầu, có thể điều chỉnh trong giai đoạn Technical Research (đặc biệt là Database nếu hosting miễn phí không hỗ trợ SQL Server).

**Nguyên tắc kỹ thuật đã thống nhất:** AI không tự truy cập cơ sở dữ liệu. Backend lấy dữ liệu cần thiết, gửi cho AI, kiểm tra kết quả rồi mới lưu hoặc trả về người dùng.

## 11. Milestones (đề xuất cho MVP, thời hạn mục tiêu 14 ngày)

Lịch dưới đây là mục tiêu, có thể điều chỉnh sau khi có kết quả Technical Research.

| Thời gian | Cột mốc |
|---|---|
| Ngày 1–2 | Duyệt Charter, Product Scope, chốt MVP, Use Case rút gọn |
| Ngày 3–4 | Technical Research: chọn Football API và hosting; xác minh điều khoản dữ liệu |
| Ngày 4–5 | ERD và kiến trúc rút gọn |
| Ngày 6–11 | Phát triển: tài khoản, Matches/Teams/Follow, tích hợp API, Admin Sync |
| Ngày 12–13 | Kiểm thử, sửa lỗi, bảo mật cơ bản |
| Ngày 14 | Deploy và rà soát cuối |

## 12. Initial Risks

| Risk | Impact | Probability | Mitigation |
|---|---|---|---|
| Phạm vi quá lớn so với thời hạn 2 tuần | High | High | Chốt MVP là lát cắt mỏng; mọi thứ ngoài MVP đẩy sang Version 2 |
| API miễn phí thiếu dữ liệu hoặc giới hạn request thấp | High | High | Cache dữ liệu trong database; chỉ hỗ trợ 1 giải đấu; chọn API sau khi nghiên cứu |
| Gói miễn phí không cho phép hiển thị dữ liệu công khai/thương mại | High | Medium | Đọc điều khoản trước khi chọn; có phương án thay thế |
| Dữ liệu từ nhiều nguồn không đồng nhất | High | Medium | Bắt đầu với một nguồn chính; chuẩn hóa dữ liệu ở lớp riêng |
| API lỗi dẫn đến hiển thị dữ liệu cũ như dữ liệu trực tiếp | High | Medium | Lưu thời điểm cập nhật và trạng thái dữ liệu; hiển thị rõ khi dữ liệu không còn mới |
| Bản quyền nội dung tin tức | High | Medium | Không đưa tin tức vào MVP; về sau chỉ dùng nguồn được phép |
| Hosting miễn phí không hỗ trợ SQL Server | Medium | Medium | Đánh giá sớm; sẵn sàng đổi cơ sở dữ liệu cho môi trường deploy |
| Một người đảm nhiệm mọi vai trò, dễ quá tải | Medium | High | Giữ tài liệu rút gọn; ưu tiên chức năng có giá trị sử dụng rõ ràng |

## 13. Project Success Criteria

MVP được xem là đạt mục tiêu khi:

1. Sản phẩm chạy trên môi trường thật và truy cập được qua đường dẫn công khai.
2. Người dùng đăng ký, đăng nhập và xem được lịch thi đấu, kết quả của ít nhất 1 giải đấu. Nếu TEAMS thuộc MVP, người dùng còn xem được thông tin cơ bản của các đội bóng trong giải đấu đó (tiêu chí chi tiết chốt trong Product Scope).
3. Dữ liệu đến từ API thật, có nguồn và thời điểm cập nhật; khi API lỗi, hệ thống báo rõ tình trạng dữ liệu.
4. User có thể theo dõi và bỏ theo dõi đội bóng; dữ liệu theo dõi được gắn với tài khoản và không bị mất sau khi đăng xuất/đăng nhập lại (nếu F09a được xác nhận trong MVP).
5. Các luồng chính được kiểm thử và không còn lỗi nghiêm trọng.
6. Đáp ứng yêu cầu bảo mật cơ bản (mã hóa mật khẩu, phân quyền, không lộ khóa API).
7. Tổng chi phí vận hành đạt mục tiêu 0 đồng (nếu Technical Research xác nhận khả thi).

Không hy sinh chất lượng dữ liệu và bảo mật chỉ để kịp ngày deploy. Nếu xung đột, ưu tiên điều chỉnh phạm vi hoặc thời gian.

## 14. Project Deliverables

**Trong MVP:**
- Project Charter (tài liệu này).
- Product Scope và danh sách MVP.
- Business Requirements và Use Case rút gọn.
- Kết quả Technical Research (Football API, hosting và điều khoản sử dụng dữ liệu).
- ERD và Data Dictionary rút gọn.
- Source Code trên GitHub.
- Test Cases cho các luồng chính.
- Hướng dẫn triển khai (README).

**Sau MVP (Version 2 trở đi):**
- SRS đầy đủ, Activity/Sequence Diagram, Domain Model.
- UI/UX Design đầy đủ.
- Test Documentation đầy đủ và Final Project Report.

## 15. Roles and Approval

| Role | Responsibility | Người đảm nhiệm | Status |
|---|---|---|---|
| Project Owner | Định hướng và phê duyệt sản phẩm | Chủ dự án | Pending |
| Developer | Phân tích, thiết kế và phát triển | Chủ dự án (kiêm nhiệm) | Pending |
| AI Assistant (ChatGPT) | Hỗ trợ phân tích, đề xuất giải pháp và review tài liệu kỹ thuật. Không có quyền phê duyệt; quyền quyết định cuối cùng thuộc Project Owner | ChatGPT | Pending |

**Document Status:** Draft – Awaiting Review