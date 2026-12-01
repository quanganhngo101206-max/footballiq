# FOOTBALL IQ – BẢN THIẾT KẾ TỔNG THỂ TRƯỚC KHI CODE

**Phiên bản:** 1.5 – Multi-Competition MVP, AI Deferred
**Trạng thái:** DRAFT – Awaiting Review
**Phạm vi:** Architecture Design → API Design → Implementation Plan

---

# 0. Nguyên tắc thiết kế

Bản thiết kế này dựa trên Product Scope v0.6, Project Charter v1.4, Football API Research v1.2, UC01–UC12 và ERD Revision 4.1. ERD vẫn ở trạng thái DRAFT – Awaiting Review; các phần phụ thuộc catalog nhiều giải/mùa phải được review trước khi trở thành baseline triển khai.

Các nguyên tắc bắt buộc:


**Baseline MVP – quyết định phạm vi:** AI Analysis (UC09/F06) được hoãn khỏi MVP. Không triển khai AI Provider, Analysis API, giao diện AI hoặc luồng tạo/regenerate. Home và Match không phụ thuộc Analysis. Module/ERD/đặc tả AI còn xuất hiện ở một số phần dưới đây chỉ là định hướng hoặc tài liệu lịch sử cho giai đoạn sau, không phải yêu cầu triển khai MVP. Admin (UC12/F10) nếu được giữ chỉ phục vụ theo dõi và yêu cầu đồng bộ dữ liệu qua UC07.


1. Không tự ý mở rộng phạm vi nghiệp vụ đã duyệt.
2. Tuân theo ERD Revision 4 gồm 9 thực thể chính và 9 nhóm quan hệ; không tự tạo thêm thực thể ngoài phạm vi đã mô tả.
3. Không tạo thêm bảng nghiệp vụ nếu chưa có yêu cầu được duyệt.
4. Backend là trung gian duy nhất giữa hệ thống và nhà cung cấp bên ngoài.
5. Football API phải được đóng gói sau interface/adapter để có thể thay thế. AI Provider không thuộc MVP; chỉ xem xét adapter khi AI được đưa trở lại roadmap.
6. Database là nguồn dữ liệu chính; Cache chỉ có nhiệm vụ tăng tốc.
7. Phân biệt quyết định đã duyệt, đề xuất kỹ thuật và vấn đề chưa xác minh.
8. Có thể xây dựng prototype bằng dữ liệu thử nghiệm, nhưng không mặc định có quyền dùng dữ liệu cho production.

## 0.1. Phân loại quyết định

| Trạng thái | Ý nghĩa |
|---|---|
| APPROVED | Quyết định nghiệp vụ hoặc thiết kế đã được duyệt |
| PROPOSED | Đề xuất kỹ thuật trong bản thiết kế |
| UNVERIFIED | Chưa có đủ bằng chứng để xác nhận |
| CONDITIONAL | Chỉ triển khai nếu đáp ứng điều kiện phạm vi và nguồn lực |

---

# 1. Architecture Design

## 1.1. Kiến trúc tổng thể

**Quyết định: Modular Monolith.**

Sử dụng một ứng dụng Spring Boot duy nhất, chia thành các module theo nghiệp vụ. Không sử dụng Microservices trong MVP.

Lý do:
- Dự án do một người phát triển.
- Các module có nghiệp vụ liên quan và sử dụng chung database.
- Không cần vận hành nhiều service độc lập.
- Giảm độ phức tạp khi triển khai, kiểm thử và bảo trì.
- Có thể tách module trong tương lai nếu quy mô thực sự yêu cầu.

Sơ đồ dưới đây mô tả các thành phần logic bên trong một ứng dụng, không phải các server độc lập:

```text
                    USER / ADMIN / GUEST
                             |
                             v
                       PRESENTATION
                    (MVC / REST Controller)
                             |
                             v
                       APPLICATION
                     (Use Case / Service)
                             |
          +------------------+------------------+
          |                  |                  |
          v                  v                  v
       AUTH              MATCH              ADMIN
          |                  |                  |
          v                  v                  v
      USER DATA          MATCH DATA         SYNC CONTROL
                             |                  |
                             v                  v
                         DATABASE <------ SYNC
                             ^                  |
                             |                  v
                     DATABASE <-> CACHE   FOOTBALL ADAPTER
                                                |
                                                v
                                           FOOTBALL API

       ANALYSIS / AI PROVIDER: DEFERRED, NOT PART OF MVP
```

### Nguyên tắc giao tiếp

- Controller tiếp nhận request, kiểm tra đầu vào ở mức phù hợp và gọi Application Service.
- Application Service điều phối nghiệp vụ.
- Repository chịu trách nhiệm truy cập database.
- Adapter/Provider giao tiếp với hệ thống bên ngoài.
- Controller không gọi Repository trực tiếp để xử lý nghiệp vụ.
- Module không tùy tiện truy cập Repository nội bộ của module khác.
- Các module cần dữ liệu của nhau phải thông qua Service hoặc interface được công khai.
- MVC Controller và REST Controller có thể cùng tồn tại nhưng phải dùng chung Application Service, không nhân đôi business logic.

## 1.2. Module và trách nhiệm

| Module | Trách nhiệm | Use Case |
|---|---|---|
| `auth` | Đăng ký, đăng nhập, đăng xuất | UC01–UC03 |
| `home` | Tổng hợp dữ liệu trang chủ | UC04 |
| `match` | Danh sách trận và chi tiết trận | UC05, UC06 |
| `team` | Danh sách đội, hồ sơ đội và trận gần đây | UC08 |
| `follow` | Theo dõi và bỏ theo dõi đội | UC10 |
| `analysis` | Module tương lai; không triển khai trong MVP | UC09 – Deferred |
| `sync` | Đồng bộ dữ liệu, quản lý trạng thái từng lần chạy | UC07 |
| `admin` | Dashboard và điều phối thao tác quản trị | UC12 |
| `common` | Cấu hình chung, exception, logging và thành phần dùng chung | F05, F11 |
| `security` | Cấu hình bảo mật, principal và dịch vụ xác thực dùng chung | Security |

### Ranh giới module

**Auth**
- Quản lý tài khoản và xác thực.
- Không xử lý dữ liệu trận đấu.

**Match**
- Đọc dữ liệu trận đấu từ database.
- Không gọi Football API khi người dùng mở danh sách hoặc chi tiết trận.
- Sử dụng dữ liệu được Sync cập nhật.

**Team**
- Đọc dữ liệu đội từ database.
- Chỉ triển khai nếu F08 được xác nhận trong MVP.

**Follow**
- Quản lý quan hệ User–Team.
- Xác định User từ tài khoản đang đăng nhập.
- Không tin `userId` từ frontend.

**Analysis (Deferred)**
- Không thuộc kiến trúc runtime cần triển khai cho MVP.
- Không tạo AI Adapter, endpoint hoặc UI trong MVP.
- Có thể tham khảo đặc tả UC09 khi đánh giá lại tính năng sau MVP.

**Sync**
- Chạy tự động theo Scheduler.
- Gọi Football API thông qua Football Adapter.
- Mapping dữ liệu provider sang mô hình nội bộ.
- Lưu dữ liệu và trạng thái SyncRun.

**Admin**
- Không sở hữu quy trình đồng bộ riêng.
- Chỉ điều phối UC07 theo quyền Admin.
- Trong MVP, Admin chỉ phục vụ trạng thái đồng bộ và yêu cầu làm mới dữ liệu; không có thao tác AI.

**Common**
- Chứa thành phần dùng chung.
- F05 là quy tắc freshness xuyên suốt, không phải module nghiệp vụ riêng.
- F11 là yêu cầu logging và bảo mật xuyên suốt.

**Security**
- Chứa cấu hình Spring Security, principal và thành phần xác thực dùng chung.
- Không trộn cấu hình security vào nghiệp vụ Auth hoặc Common một cách tùy tiện.

## 1.3. Package structure

Cấu trúc mục tiêu:

```text
com.footballiq/
├── FootballIqApplication.java
├── common/
│   ├── config/
│   ├── exception/
│   ├── response/
│   └── util/
├── security/
│   ├── config/
│   ├── service/
│   └── principal/
├── auth/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/
│       ├── request/
│       └── response/
├── home/
│   ├── controller/
│   ├── service/
│   └── dto/response/
├── match/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/response/
├── team/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/response/
├── follow/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── dto/response/
# analysis/ (Deferred – không tạo trong MVP)
├── sync/
│   ├── controller/
│   ├── scheduler/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   └── provider/
│       ├── FootballApiProvider.java
│       ├── PitchApiProvider.java
│       ├── dto/
│       └── mapper/
└── admin/
    ├── controller/
    ├── service/
    └── dto/response/
```

Không bắt buộc mọi module phải có đủ package trên. Chỉ tạo package/class khi có thành phần thực sự cần thiết; không tạo package rỗng.

### Quy tắc phụ thuộc

```text
Controller
    |
    v
Application Service
    |
    +------> Repository
    |
    +------> Module Service / Interface
    |
    +------> External Adapter
```

- `home` sử dụng `match`; Home Phase C cũng đọc Competition catalog cho Featured và Follow cho Following. Không tạo phụ thuộc vòng.
- `admin` chỉ điều phối `sync` trong MVP.
- `match` không gọi ngược `home`.
- `analysis` không phụ thuộc `admin`.
- `sync` không phụ thuộc Controller của `match`.
- Không tạo circular dependency.
- Không truy cập Repository nội bộ của module khác.

## 1.4. Công nghệ

| Thành phần | Công nghệ | Trạng thái |
|---|---|---|
| Backend | Java + Spring Boot | PROPOSED |
| Build | Maven | PROPOSED |
| Security | Spring Security | PROPOSED |
| ORM | Spring Data JPA / Hibernate | PROPOSED |
| Database | SQL Server | PROPOSED |
| Cache | Spring Cache, chỉ triển khai khi cần | PROPOSED |
| HTTP Client | Spring RestClient | PROPOSED |
| Scheduler | Spring Scheduling | PROPOSED |
| Frontend | Thymeleaf + Bootstrap | PROPOSED |
| Validation | Jakarta Validation | PROPOSED |
| Logging | SLF4J + Logback | PROPOSED |
| API testing | Postman | PROPOSED |
| Version control | Git + GitHub | PROPOSED |

### Authentication và Security

Đề xuất sử dụng **HTTP Session** cho MVP.

Lý do:
- Phù hợp Spring Security và Thymeleaf.
- Không cần xây dựng JWT và refresh token khi chưa có nhu cầu.
- Dễ quản lý trạng thái đăng nhập/đăng xuất.
- Phù hợp một ứng dụng Spring Boot tập trung.

Quy tắc:
- Session chỉ được tạo sau khi xác thực thành công và tài khoản đang hoạt động.
- Logout phải vô hiệu hóa session ở server.
- Request không có session hợp lệ không được truy cập tài nguyên yêu cầu đăng nhập.
- Phân quyền phải được kiểm tra ở Backend.
- Giữ CSRF protection cho request thay đổi dữ liệu.
- Không lưu password dạng plaintext.
- Không trả password hash về frontend.
- Không tin `userId` do frontend gửi lên.

### Frontend và REST API

MVP sử dụng Thymeleaf + Bootstrap. Ứng dụng có thể cung cấp:
1. MVC Controller phục vụ trang Thymeleaf.
2. REST Controller phục vụ request cần JSON.

Hai loại Controller dùng chung Application Service:

```text
Thymeleaf Controller ──┐
                       |
                       v
                 Application Service
                       ^
                       |
REST Controller ──────┘
```

Không xây dựng hai bộ nghiệp vụ riêng. Không bắt buộc mọi thao tác giao diện phải gọi REST API bằng JavaScript; chỉ dùng REST khi cần JSON hoặc thao tác bất đồng bộ.

### Cache

Cache không bắt buộc trong giai đoạn đầu.

Thứ tự:
1. Xây dựng database và truy vấn đúng.
2. Hoàn thành Sync.
3. Hoàn thành Match.
4. Kiểm tra hiệu năng.
5. Chỉ triển khai Cache khi có lợi ích thực tế.

Quy tắc:
- Database là nguồn dữ liệu chính.
- Cache không phải nơi lưu nghiệp vụ duy nhất.
- Cache lỗi không làm mất dữ liệu DB.
- Cache không quyết định freshness thay cho timestamp trong DB.
- Cache phải được refresh hoặc invalidate phù hợp sau khi Sync cập nhật DB.

## 1.5. Các luồng xử lý quan trọng

### A. Người dùng xem danh sách trận

```text
Browser
   |
   v
Match Controller
   |
   v
Match Service
   |
   v
Cache (nếu được triển khai)
   |
   +---- Cache Hit ------> Trả dữ liệu
   |
   +---- Cache Miss
              |
              v
        Match Repository
              |
              v
           Database
              |
              v
        Match Service
              |
              v
        Kiểm tra F05
              |
              v
        Controller trả dữ liệu
```

Không gọi Football API mỗi lần người dùng mở danh sách trận.

### B. Scheduler đồng bộ dữ liệu

```text
Scheduler
   |
   v
Sync Service
   |
   v
Tạo SyncRun (RUNNING)
   |
   v
Football API Adapter
   |
   v
Football API
   |
   v
Mapping và validation
   |
   v
Lưu dữ liệu hợp lệ theo batch
   |
   v
Refresh / Invalidate Cache (nếu có)
   |
   v
Cập nhật SyncRun
   |
   v
Hoàn tất
```

#### Vòng đời SyncRun

1. Transaction 1: tạo SyncRun `RUNNING`, ghi `started_at`, để `ended_at = NULL`.
2. Gọi API, mapping và validation dữ liệu.
3. Lưu dữ liệu theo các batch độc lập. Mỗi batch có transaction riêng.
4. Nếu một batch lỗi, rollback batch đó, giữ các batch đã commit, tiếp tục xử lý phần dữ liệu còn lại nếu có thể.
5. Transaction cuối: xác định trạng thái `SUCCESS`, `PARTIAL_SUCCESS` hoặc `FAILED`, đồng thời ghi `ended_at`.

Quy tắc:
- `SUCCESS`: toàn bộ phạm vi đồng bộ được xử lý và lưu thành công.
- `PARTIAL_SUCCESS`: có dữ liệu hợp lệ được lưu nhưng một phần phạm vi không xử lý thành công.
- `FAILED`: không xác nhận được cập nhật hợp lệ nào.
- Response hợp lệ nhưng rỗng vẫn có thể là `SUCCESS`.
- Không tự động xóa dữ liệu cũ khi API trả về danh sách rỗng.
- Cache lỗi không làm giảm trạng thái Sync nếu dữ liệu DB đã được lưu thành công.
- Nếu transaction cuối không cập nhật được SyncRun, phải ghi log; không được giả định trạng thái đã được cập nhật.
- `latest successful full sync` lấy từ `ended_at` của SyncRun có status `SUCCESS` mới nhất. `PARTIAL_SUCCESS` và `FAILED` không cập nhật mốc này.
- Không bổ sung cột đếm mới ngoài Data Dictionary; số liệu phục vụ log có thể ghi structured log.

### C. Ngăn đồng bộ chồng lấn

Scheduler và Admin có thể cùng yêu cầu chạy Sync.

MVP chạy một instance nên sử dụng in-process lock:
- Chỉ một lần Sync được hoạt động tại một thời điểm.
- Nếu đã có Sync đang chạy, yêu cầu mới bị từ chối hoặc thông báo đang xử lý.
- Không tạo SyncRun giả cho yêu cầu chưa thực sự bắt đầu.
- Việc kiểm tra lock nằm ở Backend, không dựa vào frontend.

Nếu triển khai nhiều instance trong tương lai, chuyển sang distributed lock. Không xây hệ thống khóa phân tán cho MVP một instance.

### D. AI Analysis – Deferred

Luồng Admin tạo/regenerate AI Analysis không thuộc MVP và không được triển khai. Không có request từ giao diện hoặc Backend tới AI Provider. Đặc tả UC09 được giữ làm tài liệu tham khảo cho giai đoạn sau, sau khi đánh giá lại dữ liệu, quyền sử dụng, chi phí và giá trị khác biệt.

### E. Home

```text
Home Controller
      |
      v
Home Service
      |
      v
Match Service
      |
      v
Tổng hợp và sắp xếp trận đấu
      |
      v
Render Home
```

Home chỉ tổng hợp fixtures/results từ Match. Không truy vấn Analysis, không gọi AI và không có phụ thuộc vào dữ liệu AI. Lỗi dữ liệu trận được xử lý theo quy tắc chung; không có khối AI độc lập trong MVP.

### F. Freshness – F05

- `common`: timezone config, time utility và thành phần dùng chung.
- `match`: evaluator đánh giá freshness của Match.
- Ngưỡng freshness lấy từ configuration, không hard-code.
- Không tạo module F05 riêng.
- Nếu UC08 cần áp dụng cùng quy tắc cho Team, khi đó mới tái sử dụng hoặc trích xuất evaluator thành shared component.
- Không tự đặt ngưỡng freshness khi chưa có căn cứ từ API và yêu cầu sản phẩm.

---

# 2. API Design

## 2.1. Quy ước chung

API prefix:

```text
/api/v1
```

- Dùng danh từ số nhiều cho resource.
- HTTP method thể hiện hành động.
- ID xác định resource.
- Endpoint nhạy cảm phải kiểm tra quyền ở Backend.
- Không tin `userId` từ frontend khi thao tác dữ liệu tài khoản.
- Không trả JPA Entity trực tiếp.
- Không trả password hash, API key hoặc thông tin nội bộ.
- Timestamp lưu UTC và hiển thị UTC+7 theo Data Dictionary.
- Lỗi có HTTP status phù hợp và thông báo an toàn.

Response envelope chung:

```json
{
  "success": true,
  "message": "Thao tác thành công",
  "data": {}
}
```

Response lỗi:

```json
{
  "success": false,
  "message": "Không thể xử lý yêu cầu",
  "data": null
}
```

HTTP status:

| HTTP | Ý nghĩa |
|---|---|
| 200 | Request thành công |
| 201 | Tạo resource thành công |
| 400 | Request không hợp lệ |
| 401 | Chưa xác thực |
| 403 | Không đủ quyền |
| 404 | Không tìm thấy |
| 409 | Xung đột nghiệp vụ hoặc dữ liệu không thể xử lý đồng thời |
| 500 | Lỗi hệ thống |

Không sử dụng 409 máy móc cho mọi request lặp. Follow trùng phải tuân UC10 và trả kết quả nghiệp vụ phù hợp.

## 2.2. Authentication – UC01, UC02, UC03

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Guest | Đăng ký |
| POST | `/api/v1/auth/login` | Guest | Đăng nhập |
| POST | `/api/v1/auth/logout` | User/Admin | Đăng xuất |
| GET | `/api/v1/auth/me` | User/Admin | Lấy tài khoản hiện tại |

### Register

Request:

```json
{
  "email": "user@example.com",
  "password": "example-password"
}
```

Backend:
- Trim khoảng trắng email.
- Chuyển email về lowercase.
- Kiểm tra email hợp lệ và trùng.
- Hash password trước khi lưu.
- Gán role USER mặc định.
- Không cho phép người dùng tự đăng ký ADMIN.

Không bổ sung xác minh email hoặc đặt lại mật khẩu vì chưa thuộc UC01–UC03.

### Login

Request:

```json
{
  "email": "user@example.com",
  "password": "example-password"
}
```

Backend:
- Chuẩn hóa email.
- Tìm tài khoản.
- Kiểm tra password hash.
- Kiểm tra tài khoản đang hoạt động.
- Chỉ tạo session khi tất cả điều kiện hợp lệ.

Email không tồn tại, password sai hoặc tài khoản bị vô hiệu hóa phải dùng thông báo thống nhất theo UC02:

`Thông tin đăng nhập không chính xác hoặc tài khoản không thể đăng nhập.`

### Logout

- Chỉ chấp nhận session hợp lệ.
- Invalidate session ở server.
- Không chỉ xóa cookie trên trình duyệt.
- Session cũ không được truy cập tài nguyên bảo vệ sau logout.

## 2.3. Home – UC04

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/home` | Public | Lấy dữ liệu các khối trang chủ |

Response minh họa:

```json
{
  "success": true,
  "message": "Lấy dữ liệu trang chủ",
  "data": {
    "fixtures": {
      "status": "SUCCESS",
      "items": []
    }
  }
}
```

Quy tắc:
- Phase C bổ sung sáu section độc lập: `live`, `today`, `featured`, `upcoming`, `recentResults` và `following`; mỗi section có trạng thái riêng (`SUCCESS`, `EMPTY`, `FAILED` hoặc `UNAVAILABLE`).
- `fixtures` được giữ nguyên là trường legacy tương thích. Đây không phải contract chính cho consumer mới; giữ nguyên phạm vi dữ liệu, filter theo `competitionSeasonId`, trạng thái và thứ tự ưu tiên trước Phase C. Không áp dụng filter `competitionId` mới lên `fixtures`.
- Filter tùy chọn `competitionId` chỉ áp dụng cho `live`, `today`, `upcoming` và `recentResults`. Khi có cả `competitionSeasonId` và `competitionId`, hai filter là giao điểm; FEATURED và FOLLOWING không bị lọc.
- `today` dùng ngày địa phương theo timezone user; guest dùng `Asia/Ho_Chi_Minh`. `upcoming` bao gồm bảy ngày lịch tiếp theo, theo cùng timezone.
- `recentResults` là xấp xỉ đã duyệt: status `FINISHED` và `matchTime` trong 48 giờ gần nhất; không đại diện timestamp hoàn tất thực tế.
- `live` trả `UNAVAILABLE` cho đến khi xác minh được chính xác provider status LIVE; không suy luận từ thời gian trận.
- `featured` đọc danh sách ID cấu hình global và các nhóm domestic theo provider `countryCode`. Không thay thế giải bị thiếu hoặc sai metadata; lỗi chỉ ảnh hưởng group tương ứng.
- `following` gồm đội và giải user đã theo dõi; guest nhận `UNAVAILABLE`. User đăng nhập chưa theo dõi mục nào nhận `EMPTY`.
- Fixtures legacy tiếp tục ưu tiên trận đang diễn ra, trận sẽ bắt đầu trong vòng 24 giờ tiếp theo và trận đã kết thúc trong vòng 48 giờ gần nhất. Các trận còn lại vẫn được giữ; thứ tự cũ không đổi.
- Không gọi AI khi mở Home.
- Không tự bổ sung tin tức, bảng xếp hạng hoặc dữ liệu ngoài UC04.

## 2.4. Matches – UC05, UC06

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/matches` | Public | Danh sách trận |
| GET | `/api/v1/matches/{matchId}` | Public | Chi tiết trận |
| GET | `/api/v1/competitions/seasons` | Public | Catalog mùa giải đã lưu |

### Match list

Theo UC05:
- Hai đội bóng.
- Tên Competition và nhãn CompetitionSeason.
- Thời gian thi đấu UTC+7.
- Trạng thái trận.
- Tỷ số nếu có.
- Freshness theo F05.

Quy tắc:
- Mỗi Match được truy vấn thông qua `competition_season_id`; không truy vấn trận mà không có ngữ cảnh giải đấu/mùa giải.
- Admin chọn các CompetitionSeason được phép đồng bộ; catalog có thể chứa nhiều giải/mùa do provider công bố.
- Người dùng chọn giải/mùa đã có dữ liệu; việc chọn chỉ truy vấn database, không gọi Football API trực tiếp.
- Mỗi SyncRun đồng bộ đúng một CompetitionSeason. Không mặc định đồng bộ toàn bộ catalog; lịch chạy phải tuân thủ fair-use.
- Catalog chỉ được làm mới theo yêu cầu Admin, không theo lượt xem trang.
- Scheduler tôn trọng thời gian tối thiểu 30 phút giữa các lần chạy cùng CompetitionSeason; cấu hình có thể đặt thời gian dài hơn.
- Khi có nhiều CompetitionSeason được cung cấp cho người dùng, danh sách phải hiển thị tên Competition và nhãn mùa giải để tránh trộn dữ liệu.
- Quốc gia ưu tiên của User chỉ ảnh hưởng thứ tự ưu tiên/đề xuất giải đấu quốc nội; không giới hạn các giải đấu được xem.
- Trận sắp diễn ra và trận đã kết thúc.
- Sắp xếp tăng dần theo thời gian kickoff.
- Bộ lọc ngày hoạt động trong phạm vi CompetitionSeason đang chọn.
- Không gọi Football API trực tiếp.

### Match detail

Theo UC06:
- Hai đội.
- Tên Competition và nhãn CompetitionSeason.
- Thời gian.
- Trạng thái.
- Tỷ số nếu có.

Thông tin Competition/CompetitionSeason được đọc qua quan hệ Match → CompetitionSeason → Competition. Không tự thêm events, lineups, statistics hoặc AI analysis vào UC06. Match ID sai định dạng hoặc không tồn tại phải được xử lý an toàn.

## 2.5. Teams – UC08

**CONDITIONAL:** Chỉ triển khai nếu F08 được xác nhận trong MVP.

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/teams` | Public | Danh sách đội |
| GET | `/api/v1/teams/{teamId}` | Public | Hồ sơ đội và các trận gần đây |

Quy tắc:
- Đọc dữ liệu từ DB.
- Không gọi Football API trực tiếp.
- Team là dữ liệu dùng chung toàn hệ thống, không nhân bản theo CompetitionSeason.
- Có thể xác định giải đấu/mùa mà Team tham gia thông qua các Match có Team là home hoặc away; không tạo bảng CompetitionTeam trong ERD v4.
- Nếu hiển thị giải đấu/mùa, chỉ hiển thị từ các Match/CompetitionSeason đã lưu.
- Chỉ hiển thị thông tin nguồn cung cấp.
- Không suy luận hoặc tự điền trường còn thiếu.
- Không thêm hồ sơ cầu thủ, thống kê nâng cao hoặc phân tích phong độ.
- Nếu phần trận gần đây lỗi nhưng hồ sơ đội đọc được, vẫn trả hồ sơ và thông báo phần trận gần đây không khả dụng.

## 2.6. Follow – UC10

**CONDITIONAL:** Triển khai theo mức ưu tiên và điều kiện Product Scope.

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/me/followed-teams` | User/Admin | Danh sách đội đang theo dõi |
| POST | `/api/v1/me/followed-teams/{teamId}` | User/Admin | Theo dõi đội |
| DELETE | `/api/v1/me/followed-teams/{teamId}` | User/Admin | Bỏ theo dõi đội |

Quy tắc:
- Backend xác định User từ session.
- Không nhận `userId` làm căn cứ xác định chủ sở hữu.
- Một User không có hai quan hệ theo dõi cùng một Team.
- Database bảo vệ bằng UNIQUE constraint trên cặp User–Team.

### Theo dõi đội

Nếu chưa theo dõi: tạo quan hệ và trả thông báo thành công.

Nếu đã theo dõi:
- Không tạo bản ghi mới.
- Không thay đổi dữ liệu hiện có.
- Trả thông báo đã theo dõi trước đó.

Đây là thao tác idempotent về kết quả nghiệp vụ. Không cần trả `409 Conflict` chỉ vì người dùng gửi lại yêu cầu theo dõi.

Response minh họa:

```json
{
  "success": true,
  "message": "Đội bóng đã được theo dõi trước đó",
  "data": {
    "followed": true
  }
}
```

### Bỏ theo dõi

- Nếu đang theo dõi: xóa quan hệ và trả thông báo thành công.
- Nếu chưa theo dõi: không xóa dữ liệu khác, trả thông báo chưa theo dõi.
- Không báo đã xóa thành công nếu không có quan hệ nào bị xóa.

## 2.7. Matches theo đội đang theo dõi – UC11

**DEFERRED:** UC11 không thuộc MVP hiện tại. Home hiển thị toàn bộ trận trong phạm vi dữ liệu hiện có và chỉ ưu tiên trực quan theo thời gian; không lọc trận theo danh sách đội đang theo dõi. Endpoint dưới đây chỉ là định hướng cho giai đoạn sau, chưa triển khai trong MVP.

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/me/matches` | User/Admin | Lọc trận theo đội đang theo dõi |

Quy tắc:
- Lấy danh sách đội đang theo dõi từ tài khoản hiện tại.
- Hiển thị trận có ít nhất một đội là đội được theo dõi.
- Nếu cả hai đội đều được theo dõi, trận chỉ xuất hiện một lần.
- Danh sách theo dõi rỗng là trạng thái hợp lệ, không phải lỗi.
- Không gọi Football API theo từng request lọc.
- Kế thừa phạm vi giải đấu, cách sắp xếp và quy tắc dữ liệu UC05.

## 2.8. AI Analysis – UC09 (Deferred)

**Không thuộc MVP.** Không tạo các endpoint sau trong MVP:
- `GET /api/v1/matches/{matchId}/analysis`
- `POST /api/v1/admin/matches/{matchId}/analysis`
- `POST /api/v1/admin/matches/{matchId}/analysis/regenerate`

Các quy tắc dữ liệu đầu vào, validation, versioning và quyền truy cập đã mô tả trong Use Case UC09 chỉ là định hướng cho lần đánh giá sau. Không triển khai controller/service/provider hoặc kiểm thử tích hợp AI trong MVP.

## 2.9. Synchronization – UC07

UC07 tự chạy bằng Scheduler, không yêu cầu endpoint công khai.

Nếu F10 được triển khai, bổ sung endpoint Admin:

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| POST | `/api/v1/admin/sync?competitionSeasonId={id}` | Admin | Đồng bộ ngay một mùa đã bật |
| GET | `/api/v1/admin/sync-runs` | Admin | Xem trạng thái các lần chạy |

`POST /sync` chỉ yêu cầu UC07 thực hiện lại cho mùa được chọn, không tạo quy trình đồng bộ riêng cho Admin. Không chạy hàng loạt mùa trong một request thủ công.

Quy tắc:
- Mỗi lần đồng bộ theo giải đấu phải gắn với đúng một `CompetitionSeason` và lưu `competition_season_id` trong SyncRun.
- Scheduler chỉ đồng bộ CompetitionSeason được Admin bật; mỗi SyncRun gắn với một season và lịch chạy tuân thủ fair-use/rate limit.
- `competition_season_id` có thể NULL chỉ với tác vụ đồng bộ/kiểm tra thực sự ở phạm vi toàn hệ thống.
- Có thể từ chối yêu cầu mới nếu một lần Sync cùng phạm vi đang chạy.
- Không để Scheduler và Admin chạy chồng lấn trên cùng CompetitionSeason.
- Lưu SyncRun theo vòng đời đã định nghĩa.
- Cache lỗi không làm mất dữ liệu DB.
- Trạng thái DB Sync và trạng thái Cache phải được theo dõi riêng.
- Không coi `PARTIAL_SUCCESS` là lần đồng bộ thành công đầy đủ.

## 2.10. Administration – UC12

**CONDITIONAL:** Chỉ triển khai khi F10 được xác nhận trong MVP. Phạm vi giới hạn ở trạng thái đồng bộ và yêu cầu làm mới dữ liệu.

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| GET | `/api/v1/admin/dashboard` | Admin | Thông tin trạng thái đồng bộ tổng hợp (nếu cần) |
| POST | `/api/v1/admin/sync?competitionSeasonId={id}` | Admin | Đồng bộ ngay một mùa đã bật |
| GET | `/api/v1/admin/sync-runs` | Admin | Xem trạng thái các lần chạy |

`POST /sync` chỉ yêu cầu UC07 thực hiện lại cho mùa được chọn, không tạo quy trình đồng bộ riêng cho Admin. Không chạy hàng loạt mùa trong một request thủ công.

Dashboard tối thiểu chỉ hiển thị:
- Trạng thái lần Sync gần nhất.
- Thời gian bắt đầu và kết thúc.
- Thời điểm Sync thành công đầy đủ gần nhất.
- Kết quả lần chạy, bao gồm trạng thái thành công một phần hoặc thất bại nếu có.

Không tự thêm biểu đồ, thống kê tổng hợp, chức năng AI, lịch sử quản trị hoặc chức năng xóa/khôi phục dữ liệu.

Quy tắc:
- Chỉ Admin truy cập.
- Không tự động đồng bộ khi mở dashboard.
- Không tạo Sync Service thứ hai; UC12 chỉ gọi UC07.
- Không có endpoint hoặc thao tác AI trong UC12 của MVP.

## 2.11. Ma trận phân quyền

| Nhóm chức năng | Guest | User | Admin |
|---|---:|---:|---:|
| Register/Login | Có | Có | Có |
| Logout / Me | Không | Có | Có |
| Home | Có | Có | Có |
| Match list | Có | Có | Có |
| Match detail | Có | Có | Có |
| Team list/profile | Có* | Có* | Có* |
| Follow teams | Không | Có* | Có* |
| Followed matches | Không | Có* | Có* |
| Admin dashboard | Không | Không | Có |
| Manual Sync | Không | Không | Có |

`*` Chức năng điều kiện, phụ thuộc phạm vi MVP được xác nhận.

---

# 3. Implementation Plan

## 3.1. Thứ tự triển khai chính thức

| Thứ tự | Giai đoạn | Công việc |
|---:|---|---|
| 1 | Project Setup | Tạo/chuẩn hóa Spring Boot project, Maven, cấu hình môi trường, Git |
| 2 | Database | Tạo database và 9 bảng theo Data Dictionary v4 |
| 3 | Common | Exception handling, response, logging, config |
| 4 | Auth | UC01–UC03, Spring Security, HTTP Session |
| 5 | Football API Integration | Provider interface, adapter, DTO, mapping |
| 6 | Sync | UC07, Scheduler, SyncRun, lưu dữ liệu |
| 7 | Match | UC05–UC06 |
| 8 | Freshness | F05 |
| 9 | Home | UC04 |
| 10 | Conditional Features | UC08, UC10, UC12 nếu đủ điều kiện; UC11 vẫn Deferred |
| 11 | Testing | Kiểm thử tổng thể nghiệp vụ, bảo mật, lỗi và transaction |
| 12 | Deployment | Production sau khi xác minh đủ điều kiện |

AI Analysis không nằm trong thứ tự triển khai MVP. Nếu được xem xét sau MVP, phải lập lại kế hoạch và xác minh dữ liệu/chi phí/quyền sử dụng trước.

Không cần hoàn thành toàn bộ giao diện trước khi kiểm thử Backend. Mỗi giai đoạn phải có kiểm thử tối thiểu trước khi chuyển sang giai đoạn phụ thuộc.

## 3.2. Project Setup

- Kiểm tra và chuẩn hóa Spring Boot project hiện có; không tạo project mới nếu skeleton hiện tại đáp ứng yêu cầu.
- Cấu hình Java và Maven.
- Cấu hình SQL Server connection.
- Cấu hình Spring Security.
- Cấu hình Thymeleaf và Bootstrap.
- Cấu hình logging.
- Tạo Git repository nếu chưa có.
- Tạo `.gitignore`.
- Tách cấu hình môi trường và secret.

Không đưa API key, password database hoặc secret vào Git. Secret lấy từ environment variables hoặc cấu hình không commit.

## 3.3. Database

Tạo đúng 9 bảng theo Data Dictionary v4 sau khi ERD v4 được phê duyệt:

1. `User` (tên bảng vật lý có thể dùng `users` để tránh tên dễ xung đột).
2. `Team`.
3. `Match`.
4. `AIAnalysisVersion`.
5. `FollowedTeam`.
6. `SyncRun`.
7. `Country`.
8. `Competition`.
9. `CompetitionSeason`.

Không tạo thêm bảng nghiệp vụ ngoài chín bảng này trong phạm vi ERD v4. Không tạo `Role`, `League`, `RecordSyncInfo`, `CompetitionTeam`, `MatchEvent`, `MatchLineup` hoặc `MatchStatistic` trong lần tạo database hiện tại.

Các bảng Events, Lineups và Statistics vẫn nằm ngoài ERD chính, chờ điều kiện API và thay đổi phạm vi được duyệt.

### Ràng buộc bắt buộc

- Email User không trùng sau chuẩn hóa.
- Một User không theo dõi cùng một Team hai lần.
- Home Team và Away Team của một Match phải khác nhau: `CHECK (home_team_id <> away_team_id)`.
- Một Match có tối đa một AI version hiện hành.
- `SyncRun.status` nằm trong tập trạng thái đã duyệt.
- `RUNNING` yêu cầu `ended_at IS NULL`.
- Trạng thái kết thúc yêu cầu `ended_at IS NOT NULL`.
- `content_changed_at` của Team và Match là `NOT NULL`.
- Timestamp lưu UTC, hiển thị UTC+7.
- PK/FK đúng ERD đã duyệt.
- Các CHECK về score và duration giữ đúng Data Dictionary v4. Bảo đảm đầy đủ FK của `User.preferred_country_id`, `Match.competition_season_id` và `SyncRun.competition_season_id`; Match bắt buộc thuộc một CompetitionSeason.

Không tự đổi tên cột, kiểu dữ liệu hoặc nullable của Data Dictionary nếu chưa có lý do kỹ thuật được xác định. Constraint Home Team khác Away Team là cách triển khai kỹ thuật cho quy tắc ERD đã được duyệt, không phải quyết định nghiệp vụ mới.

### Quy tắc bảng và entity

Entity Java có thể giữ tên `User`, nhưng tên bảng SQL Server nên dùng tên vật lý không xung đột, ví dụ `users`. Tên bảng/cột thực tế phải được ánh xạ rõ ràng trong JPA.

### Transaction

**AI versioning**
- Validate output trước transaction.
- Lưu version mới với `is_current = 0`.
- Hạ version cũ về `0`.
- Đặt version mới thành `1`.
- Thực hiện trong một transaction.
- DB lỗi thì rollback, version cũ vẫn hiện hành.
- Xử lý regenerate đồng thời và bảo vệ bằng filtered unique index cùng logic Backend.

**Sync**
- Tạo SyncRun `RUNNING` trong transaction riêng.
- Lưu dữ liệu theo batch, mỗi batch có transaction riêng.
- Batch lỗi rollback riêng batch đó; các batch đã commit vẫn được giữ.
- Transaction cuối cập nhật trạng thái SyncRun và `ended_at`.
- Không báo `SUCCESS` nếu dữ liệu chưa được xác nhận lưu.
- Lưu một phần thành công thì `PARTIAL_SUCCESS`.
- Không xác nhận được cập nhật hợp lệ nào thì `FAILED`.
- Cache lỗi tách biệt với trạng thái lưu DB.

## 3.4. Common

Triển khai:
- Cấu hình chung.
- Global exception handling.
- Response DTO chung.
- Logging.
- Cấu hình thời gian.
- Các utility thực sự dùng chung.

Không đưa nghiệp vụ cụ thể của Match, Sync hoặc Analysis vào Common.

F05:
- `common` giữ timezone config, time utility và thành phần dùng chung.
- `match` triển khai freshness evaluator cho Match.
- Ngưỡng lấy từ configuration, không hard-code.
- Chỉ trích xuất evaluator dùng chung cho Team khi UC08 thực sự cần.

Security có package riêng, không mặc định đặt toàn bộ Security trong Common.

## 3.5. Auth

Triển khai:
1. Register.
2. Login.
3. Logout.
4. Kiểm tra session.
5. Phân quyền USER/ADMIN.
6. Bảo vệ endpoint.
7. Kiểm thử truy cập trái quyền.

Kiểm thử:
- Email trùng.
- Email không hợp lệ.
- Password sai.
- Email không tồn tại.
- Tài khoản disabled.
- Guest truy cập endpoint yêu cầu đăng nhập.
- User truy cập endpoint Admin.
- Logout và thử sử dụng session cũ.

Không triển khai xác minh email hoặc quên mật khẩu vì chưa thuộc UC01–UC03.

## 3.6. Football API Integration

Cấu trúc:

```text
sync/
  provider/
    FootballApiProvider.java
    PitchApiProvider.java
    dto/
    mapper/
```

- `FootballApiProvider` là interface nội bộ.
- `PitchApiProvider` là implementation cụ thể cho prototype.
- DTO giữ cấu trúc response riêng của provider.
- Mapper chuyển dữ liệu provider sang model nội bộ.
- SyncService chỉ phụ thuộc interface và model nội bộ, không phụ thuộc trực tiếp DTO PitchAPI.
- Khi đổi nhà cung cấp, triển khai adapter và mapper mới, không viết lại Match Service.

Quy tắc:
- Không đưa JSON provider trực tiếp vào Entity.
- Không phụ thuộc cố định vào tên field của một API.
- Không coi dữ liệu chưa xác minh là dữ liệu chính thức.
- Không tự suy ra trường nguồn không cung cấp.
- Ghi nhận lỗi, giới hạn request và dữ liệu thiếu.

## 3.7. Sync

Triển khai UC07:
- Scheduler.
- Sync Service.
- Football API Adapter.
- Mapping.
- Validation.
- Lưu Team và Match.
- Quản lý SyncRun.
- Refresh/Invalidate Cache nếu có.

Kiểm thử:
- API trả dữ liệu hợp lệ.
- API trả response rỗng.
- API timeout.
- API lỗi.
- API rate limit.
- Thiếu trường bắt buộc.
- Thiếu trường tùy chọn.
- Dữ liệu không mapping được.
- DB save lỗi.
- Lưu một phần.
- Cache lỗi.
- Scheduler và Admin yêu cầu đồng bộ đồng thời.

Không triển khai đồng bộ Events, Lineups hoặc Statistics trong phạm vi database hiện tại.

## 3.8. Match

Triển khai:
- Danh sách trận.
- Chi tiết trận.
- Mapping status đã xác minh.
- Hiển thị tỷ số khi có.
- Hiển thị thời gian UTC+7.
- Đọc dữ liệu từ DB.
- Xử lý không có dữ liệu và lỗi truy vấn.

Không gọi Football API trong Match Controller hoặc Match Service.

## 3.9. Freshness – F05

Áp dụng cho dữ liệu bóng đá được đồng bộ từ Football API.

Ba trạng thái:
1. Trong ngưỡng cập nhật kỳ vọng.
2. Vượt ngưỡng cập nhật kỳ vọng: dữ liệu cũ.
3. Không đủ cơ sở xác định: freshness không xác định.

Khi API lỗi:
- Vẫn có thể hiển thị dữ liệu đã lưu.
- Thể hiện dữ liệu cũ nếu xác định đã quá hạn.
- Hiển thị thời điểm cập nhật gần nhất.
- Không hiển thị dữ liệu cũ như dữ liệu live.

Ngưỡng freshness phải xác định theo từng loại dữ liệu sau khi có thông tin kỹ thuật. Không tự đặt một ngưỡng chung. F05 không tự động áp dụng cho AI Analysis nếu Product Scope chưa quy định.

## 3.10. Analysis – Deferred

Không triển khai UC09/F06 trong MVP:
- Không đăng ký AI Provider, Analysis Controller hoặc Analysis Service trong runtime mặc định của MVP.
- Không cung cấp endpoint, UI hoặc luồng tạo/regenerate/xem AI Analysis.
- Không gọi AI Provider từ Scheduler, Home, Match hoặc Admin.
- Không đưa kiểm thử AI vào Definition of Done MVP.

**Ranh giới giữa source code và runtime:** Source code Analysis hiện có được giữ lại làm nền tảng tham khảo cho V2, nhưng không được kích hoạt trong runtime MVP mặc định. Trong implementation hiện tại, các class `AnalysisController`, `AdminAnalysisController`, `AnalysisService` và `RestAIProvider` sử dụng `@Profile("analysis")`; cấu hình AI được tách sang `application-analysis.properties`. Khi không kích hoạt profile `analysis`, các bean này không được đăng ký và cấu hình AI riêng của profile không được nạp. Entity, repository, DTO và bảng `AIAnalysisVersion` được giữ lại; việc giữ source/schema không đồng nghĩa chức năng Analysis thuộc MVP.

Việc bật profile `analysis` chỉ dành cho môi trường phát triển/đánh giá V2 sau khi có quyết định đưa tính năng trở lại roadmap. Không bật profile này trong cấu hình triển khai MVP. Trước khi đưa trở lại kế hoạch, phải xác minh giá trị khác biệt, dữ liệu thống kê, quyền sử dụng dữ liệu, chi phí và cách đánh giá chất lượng đầu ra.

## 3.11. Home

Triển khai UC04 sau khi Match hoạt động.

Home tổng hợp:
- Sáu section API độc lập cùng trường `fixtures` legacy tương thích như quy định tại UC04. `fixtures` giữ nguyên filter theo mùa và thứ tự cũ; không dùng để thay thế bằng cách ghép sáu section.
- FOLLOWING bao gồm cả đội và giải được user theo dõi; guest không truy vấn Follow.
- FEATURED được cấu hình qua `home.featured.global-competition-ids` và `home.featured.domestic[<provider-country-code>]`; không dùng quốc gia hồ sơ user để chọn giải domestic.

Quy tắc ưu tiên fixtures/results legacy:
- Nhóm ưu tiên: trận đang diễn ra, trận có kickoff trong 24 giờ tiếp theo và trận kết thúc trong 48 giờ gần nhất.
- Các trận khác vẫn hiển thị ở nhóm thông thường.
- Thứ tự trong nhóm ưu tiên: đang diễn ra trước; sắp diễn ra theo kickoff tăng dần; vừa kết thúc theo kickoff giảm dần. Nhóm thông thường sắp xếp kickoff giảm dần.

Home không có khối AI và không gọi AI khi tải trang. Home đọc dữ liệu Match, Competition catalog cho Featured và Follow cho Following.

## 3.12. Conditional Features

| Use Case | Chức năng | Điều kiện |
|---|---|---|
| UC08 | Team list/profile | F08 được xác nhận |
| UC10 | Follow/unfollow | F09a được xác nhận |
| UC11 | Followed matches | Deferred, không thuộc MVP hiện tại; xem xét sau MVP |
| UC12 | Admin dashboard | F10 được xác nhận |

Ưu tiên hoàn thành Must trước. UC11/F09b được hoãn khỏi MVP hiện tại; không xây endpoint lọc trận theo đội theo dõi. Nếu thiếu nguồn lực cho các Should còn lại, cắt theo thứ tự ưu tiên đã chốt trong Product Scope: F10, F08, F09a. F09b không nằm trong thứ tự cắt vì đã được hoãn khỏi MVP. Việc cắt một tính năng không được làm ảnh hưởng nền tảng Must. Nếu F09a không khả thi, phải đánh giá lại F01 hoặc phương án thay thế account-based đã được Product Scope quy định, không tự ý bỏ qua phụ thuộc.

## 3.13. Testing

Kiểm thử theo từng giai đoạn, không đợi code xong toàn bộ.

| Giai đoạn | Kiểm thử |
|---|---|
| Database | PK, FK, UNIQUE, CHECK, transaction |
| Auth | Register, login, logout, quyền truy cập |
| Sync | API lỗi, response rỗng, thiếu dữ liệu, partial success |
| Match | Không có dữ liệu, thiếu tỷ số, lỗi truy vấn |
| Freshness | Mới, cũ, không xác định |
| Home | Không có dữ liệu trận, lỗi truy vấn và trạng thái rỗng |
| Follow | Theo dõi trùng, bỏ theo dõi khi chưa có |
| Security | User không thể gọi endpoint Admin |
| Concurrency | Sync chồng lấn |

Kiểm thử bám theo các luồng và alternative flows đã duyệt trong UC01–UC12. Kiểm thử tối thiểu phải hoàn thành ở mỗi giai đoạn trước khi chuyển sang giai đoạn phụ thuộc.

## 3.14. Deployment

Chỉ triển khai production sau khi:
- Hoàn thành kiểm thử nghiệp vụ.
- Hoàn thành kiểm thử bảo mật.
- Cấu hình secret đúng cách.
- Xác minh quyền sử dụng dữ liệu Football API.
- Xác minh quyền lưu trữ và hiển thị công khai.

---

# 4. Các vấn đề chưa xác minh

Không tự động chuyển các mục sau thành APPROVED chỉ vì đã có kiến trúc hoặc code.

| Vấn đề | Trạng thái | Ảnh hưởng |
|---|---|---|
| Quyền lưu trữ dữ liệu PitchAPI | UNVERIFIED | Có thể chặn production |
| Quyền hiển thị công khai | UNVERIFIED | Có thể chặn production |
| API coverage theo từng CompetitionSeason, đặc biệt V.League | UNVERIFIED | Không khẳng định provider hỗ trợ giải đấu khi chưa kiểm thử/xác minh |
| Match status mapping | UNVERIFIED | Cần xác minh trước Sync chính thức |
| Trường dữ liệu Team | UNVERIFIED | Ảnh hưởng UC08 |
| Ngưỡng freshness từng loại dữ liệu | UNVERIFIED | Cần quyết định trước khi hoàn thiện F05 |
| Khoảng thời gian Scheduler | UNVERIFIED | Cấu hình theo khả năng API và nhu cầu sản phẩm |
| Attribution, commercial use và nghĩa vụ khi chấm dứt dịch vụ | UNVERIFIED | Có thể ảnh hưởng production |

### Quy tắc xử lý

**PitchAPI:** Có thể dùng làm provider thử nghiệm kỹ thuật. Gọi API thành công không chứng minh có quyền sử dụng thương mại hoặc công khai.


**Status mapping:** Không tự đoán ý nghĩa mã trạng thái. Phải mapping dựa trên tài liệu hoặc kiểm thử xác thực.

**Team fields:** Không tự bổ sung dữ liệu hồ sơ đội nếu API không cung cấp.

**Freshness:** Không tự đặt thời hạn cập nhật khi chưa có căn cứ.


---

# 5. Kết luận thiết kế

## 5.1. Các quyết định thiết kế

| Hạng mục | Quyết định | Trạng thái |
|---|---|---|
| Architecture | Modular Monolith | APPROVED |
| Backend | Java + Spring Boot | APPROVED |
| Frontend MVP | Thymeleaf + Bootstrap | APPROVED |
| Database | SQL Server | APPROVED |
| ORM | Spring Data JPA | APPROVED |
| Security | Spring Security + HTTP Session | APPROVED |
| External HTTP | Spring RestClient | APPROVED |
| Scheduler | Spring Scheduling | APPROVED |
| Cache | Spring Cache, triển khai khi cần | APPROVED |
| API | REST API `/api/v1` kết hợp MVC | APPROVED |
| Football API | Provider abstraction, chưa khóa nhà cung cấp production | APPROVED |
| AI Analysis | Deferred, không thuộc MVP | DEFERRED |
| Database model | ERD Revision 4.1: 9 thực thể, 9 nhóm quan hệ, catalog metadata | DRAFT – Awaiting Review |
| Sync transaction | SyncRun riêng, lưu dữ liệu theo batch transaction | APPROVED |
| Implementation | Project Setup → Database → Common → Auth → Integration → Sync → Match → Freshness → Home → Conditional Features | APPROVED |

## 5.2. Những điều không thay đổi

- UC09/F06 được Deferred khỏi MVP; các Use Case còn lại phải được đối chiếu với Product Scope v0.6.
- ERD Revision 4.1 gồm 9 thực thể và 9 nhóm quan hệ; trạng thái DRAFT – Awaiting Review.
- Data Dictionary v4.1 tương ứng ERD Revision 4.1; chưa là baseline triển khai cho đến khi được phê duyệt.
- F10 là Must cho catalog/sync selection; F08 và F09a vẫn là Should có điều kiện; F06 và F09b Deferred.
- Các chức năng Should vẫn có điều kiện theo Product Scope v0.6.
- Licensing và dữ liệu API vẫn chưa xác minh.
- Home Team và Away Team phải khác nhau là quy tắc ERD đã duyệt; CHECK constraint chỉ là cách thực thi ở database, không phải quyết định nghiệp vụ mới.

## 5.3. Mốc chuyển sang triển khai

Bản thiết kế 1.5 cập nhật phạm vi MVP để hoãn AI Analysis và hỗ trợ catalog nhiều giải/mùa, đồng thời vẫn giữ trạng thái review của ERD Revision 4.1. Chỉ sau khi Project Owner review và phê duyệt ERD v4.1 cùng các thay đổi liên quan trong tài liệu này, bản thiết kế mới trở thành baseline cho giai đoạn triển khai. Không tự coi trạng thái DRAFT là APPROVED.

Thứ tự tiếp theo:

1. **Project Setup:** kiểm tra và chuẩn hóa Spring Boot project hiện có.
2. **Database:** chỉ sau khi ERD v4 được phê duyệt, đối chiếu Data Dictionary v4, tạo SQL Server database và đúng 9 bảng; kiểm tra PK/FK/UNIQUE/CHECK/index.
3. **Common:** exception handling, response, logging và cấu hình dùng chung.
4. **Auth:** triển khai UC01–UC03 và kiểm thử.

Chưa tạo database hoặc viết code nghiệp vụ trước khi bắt đầu đúng giai đoạn tương ứng.

**Kết luận:** Đây là bản cập nhật thiết kế kỹ thuật theo Product Scope v0.6 và ERD Revision 4.1, hiện ở trạng thái DRAFT – Awaiting Review. Catalog chỉ phản ánh giải/mùa provider công bố, không đảm bảo bao phủ toàn cầu; coverage và quyền sử dụng dữ liệu phải được xác minh. Chỉ các quyết định đã được Project Owner phê duyệt mới được dùng làm baseline triển khai. Các vấn đề UNVERIFIED tiếp tục được xác minh độc lập, không tự động coi là đã giải quyết.