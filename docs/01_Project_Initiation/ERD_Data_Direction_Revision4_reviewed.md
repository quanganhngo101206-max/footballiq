# FOOTBALL IQ – ERD & DATA DICTIONARY

**Revision:** 4.1
**Trạng thái:** DRAFT – Awaiting Review
**Phạm vi:** Chín thực thể chính, hỗ trợ dữ liệu nhiều quốc gia,
nhiều giải đấu và nhiều mùa giải.

**Ghi chú review:** Catalog lưu nguyên `country_code` 3 ký tự của provider trong Competition; chưa suy diễn mã này thành `Country.code` ISO alpha-2.

---

## 1. Tổng quan thiết kế

### 1.1. Chín thực thể chính

| STT | Thực thể | Trạng thái |
|---|---|---|
| 1 | `User` | ADJUSTED |
| 2 | `Team` | APPROVED |
| 3 | `Match` | ADJUSTED |
| 4 | `AIAnalysisVersion` | APPROVED |
| 5 | `FollowedTeam` | APPROVED |
| 6 | `SyncRun` | ADJUSTED |
| 7 | `Country` | NEW |
| 8 | `Competition` | NEW |
| 9 | `CompetitionSeason` | NEW |

Mô hình hỗ trợ quản lý dữ liệu bóng đá theo cấu trúc:

Country → Competition → CompetitionSeason → Match.

Team là thực thể dùng chung toàn hệ thống, không được
nhân bản theo từng giải đấu hoặc mùa giải.

MVP có thể lưu nhiều Competition và CompetitionSeason trong catalog.
Admin chọn từng CompetitionSeason được phép đồng bộ; mỗi SyncRun vẫn
đại diện đúng một CompetitionSeason. Catalog/coverage của provider không
đồng nghĩa mọi giải trên thế giới đều có dữ liệu hoặc quyền hiển thị.

### 1.2. Các nhóm quan hệ

| STT | Quan hệ | Cardinality |
|---|---|---|
| 1 | Country – Competition | Country 1 – 0..N Competition |
| 2 | Competition – CompetitionSeason | Competition 1 – 0..N CompetitionSeason |
| 3 | CompetitionSeason – Match | CompetitionSeason 1 – 0..N Match |
| 4 | Team – Match (Home) | Team 1 – 0..N Match |
| 5 | Team – Match (Away) | Team 1 – 0..N Match |
| 6 | User – Country | Country 1 – 0..N User |
| 7 | User – FollowedTeam | User 1 – 0..N FollowedTeam |
| 8 | Team – FollowedTeam | Team 1 – 0..N FollowedTeam |
| 9 | Match – AIAnalysisVersion | Match 1 – 0..N AIAnalysisVersion |

Các quy tắc quan hệ:

- User có thể chọn một Country làm quốc gia ưu tiên.
- User chưa chọn quốc gia được phép có preferred_country_id = NULL.
- Competition có thể thuộc một Country.
- Competition không thuộc một quốc gia cụ thể có country_id = NULL.
- Một Competition có nhiều CompetitionSeason.
- Một CompetitionSeason thuộc đúng một Competition.
- Một Match thuộc đúng một CompetitionSeason.
- Một Match có đúng một đội nhà và một đội khách.
- Đội nhà và đội khách phải khác nhau.
- Một Team có thể tham gia nhiều CompetitionSeason.
- User – Team là quan hệ N:N thông qua FollowedTeam.
- Một User không thể theo dõi trùng một Team.
- Một Match có thể có nhiều phiên bản AI.
- Mỗi Match có tối đa một phiên bản AI đang được hiển thị.
- Các phiên bản AI cũ được giữ lại, không ghi đè.

Các Team tham gia CompetitionSeason có thể được xác định
thông qua home_team_id và away_team_id của các Match.

Chưa tạo thực thể CompetitionTeam trong Revision 4.

### 1.3. Các đối tượng không tạo thực thể riêng

| Đối tượng | Cách xử lý |
|---|---|
| Role | Thuộc tính `role` trong User |
| DataSource | Chưa cần thực thể riêng |
| RecordSyncInfo | Timestamp được lưu trực tiếp trong Team và Match |
| Scheduler | Thành phần kỹ thuật |
| Cache | Thành phần kỹ thuật |
| Football API | Nguồn dữ liệu bên ngoài |
| AI Provider | Dịch vụ bên ngoài |
| Guest | Vai trò truy cập, không phải bản ghi User |
| CompetitionTeam | Chưa cần trong Revision 4 |

### 1.4. Nguyên tắc quản lý quốc gia, giải đấu và mùa giải

Các thực thể `Country`, `Competition` và `CompetitionSeason` thuộc ERD chính Revision 4, không phải Candidate entities.

- `Country` là danh mục quốc gia dùng chung; `User.preferred_country_id` chỉ phục vụ ưu tiên hiển thị, không giới hạn quyền xem giải đấu.
- `Competition` đại diện cho giải đấu; `country_id` có thể NULL với giải đấu liên lục địa hoặc quốc tế không thuộc một quốc gia cụ thể.
- `CompetitionSeason` đại diện cho một mùa của Competition; `is_active` đánh dấu mùa được Admin cho phép đồng bộ. Mỗi Competition bật tối đa một mùa tại một thời điểm.
- Một Match luôn thuộc đúng một CompetitionSeason. Team vẫn là thực thể dùng chung, không nhân bản theo giải đấu hoặc mùa giải.
- Catalog có thể chứa nhiều Competition và CompetitionSeason. Admin chọn các mùa được đồng bộ; mỗi SyncRun gắn với đúng một mùa và không gộp nhiều mùa vào một lần chạy.

Các thực thể `MatchEvent`, `MatchLineup` và `MatchStatistic` vẫn nằm ngoài ERD chính. Chỉ xem xét bổ sung khi Football API cung cấp dữ liệu, quyền sử dụng được xác minh và Product Scope/F04 được cập nhật, phê duyệt.


## 2. Data Dictionary

### 2.1. User

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `email` | NVARCHAR(254) | Không | UNIQUE | Email đăng nhập |
| `password_hash` | NVARCHAR(255) | Không | | Mật khẩu đã hash |
| `role` | VARCHAR(10) | Không | DEFAULT `USER`, CHECK | Quyền tài khoản |
| `enabled` | BIT | Không | DEFAULT 1 | Tình trạng tài khoản |
| `preferred_country_id` | BIGINT | Có | FK → Country.id | Quốc gia ưu tiên của User |

**Quy tắc email:**

- Trim khoảng trắng ở đầu và cuối.
- Chuyển email về lowercase trước khi lưu.
- Kiểm tra trùng sau khi chuẩn hóa.
- Không phụ thuộc hoàn toàn vào collation của Database để bảo đảm tính duy nhất.

Ràng buộc role:

```sql
CHECK (role IN ('USER', 'ADMIN'))
```

Không tạo bảng Role riêng.

### 2.2. Team

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `external_id` | NVARCHAR(100) | Không | UNIQUE theo source | ID từ nguồn dữ liệu |
| `source_name` | NVARCHAR(100) | Không | | Tên nguồn cung cấp |
| `name` | NVARCHAR(200) | Không | | Tên đội bóng |
| `last_synced_at` | DATETIME2 | Không | | Lần đồng bộ bản ghi thành công gần nhất |
| `content_changed_at` | DATETIME2 | Không | | Thời điểm nội dung thay đổi gần nhất |

Ràng buộc duy nhất:

```sql
UNIQUE (source_name, external_id)
```

Khi tạo bản ghi Team mới:

- `content_changed_at` được khởi tạo theo thời điểm nội dung ban đầu được ghi nhận.
- `last_synced_at` được khởi tạo theo thời điểm bản ghi được đồng bộ và xử lý thành công lần đầu.

Chưa tự thêm logo, sân vận động, quốc gia hoặc huấn luyện viên. Các trường này cần được đối chiếu với dữ liệu API thực tế và yêu cầu hiển thị UC08.

### 2.3. Match

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `external_id` | NVARCHAR(100) | Không | UNIQUE theo source | ID trận đấu từ nguồn |
| `source_name` | NVARCHAR(100) | Không | | Tên nguồn cung cấp |
| `competition_season_id` | BIGINT | Không | FK → CompetitionSeason.id | Giải đấu và mùa giải của trận |
| `home_team_id` | BIGINT | Không | FK → Team.id | Đội nhà |
| `away_team_id` | BIGINT | Không | FK → Team.id | Đội khách |
| `match_time` | DATETIME2 | Không | | Thời gian trận đấu, lưu UTC |
| `match_time_known` | BIT | Không | DEFAULT 1 | Provider có cung cấp giờ kickoff chính xác hay chỉ có ngày |
| `status` | VARCHAR(30) | Không | Mapping tại UC07 | Trạng thái nội bộ |
| `home_score` | INT | Có | CHECK | Tỷ số đội nhà |
| `away_score` | INT | Có | CHECK | Tỷ số đội khách |
| `duration_minutes` | INT | Có | CHECK nếu có thì lớn hơn 0 | Thời lượng trận đấu |
| `last_synced_at` | DATETIME2 | Không | | Lần đồng bộ bản ghi thành công gần nhất |
| `content_changed_at` | DATETIME2 | Không | | Thời điểm nội dung thay đổi gần nhất |

Ràng buộc tỷ số:

```sql
CHECK (
    (home_score IS NULL AND away_score IS NULL)
    OR
    (
        home_score IS NOT NULL
        AND away_score IS NOT NULL
        AND home_score >= 0
        AND away_score >= 0
    )
)
```

Ràng buộc đội nhà và đội khách:

```sql
CHECK (home_team_id <> away_team_id)
```

Ràng buộc thời lượng:

```sql
CHECK (
    duration_minutes IS NULL
    OR duration_minutes > 0
)
```

Ràng buộc duy nhất:

```sql
UNIQUE (source_name, external_id)
```

**Quy tắc status:**

- `status` được Backend mapping và lưu trong quá trình UC07.
- Danh sách giá trị nội bộ cần được chốt từ quy tắc mapping UC07 trước khi thêm CHECK constraint.
- Không tự áp đặt một danh sách trạng thái mới vào Data Dictionary.

**Quy tắc duration:**

- `duration_minutes` có thể NULL trong Database.
- UC09 vẫn được phép tạo phân tích khi trường này thiếu; AI phải ghi nhận thời lượng chưa xác định và không được tự suy diễn.
- Khả năng Football API cung cấp thời lượng trận đấu vẫn cần được xác minh.

Khi tạo Match mới:

- `content_changed_at` được khởi tạo theo thời điểm nội dung ban đầu được ghi nhận.
- `last_synced_at` được khởi tạo theo thời điểm bản ghi được đồng bộ và xử lý thành công lần đầu.

### 2.4. FollowedTeam

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh quan hệ |
| `user_id` | BIGINT | Không | FK → User.id | User theo dõi |
| `team_id` | BIGINT | Không | FK → Team.id | Team được theo dõi |
| `created_at` | DATETIME2 | Không | DEFAULT thời điểm hiện tại | Thời điểm bắt đầu theo dõi |

Ràng buộc:

```sql
UNIQUE (user_id, team_id)
```

Quy tắc:

- `user_id` phải được xác định từ phiên đăng nhập.
- Backend không tin tưởng `user_id` do Frontend tự gửi lên.
- Mỗi User chỉ có một quan hệ theo dõi với một Team.
- Khi bỏ theo dõi, chỉ xóa quan hệ tương ứng trong `FollowedTeam`.

### 2.5. AIAnalysisVersion

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh phiên bản |
| `match_id` | BIGINT | Không | FK → Match.id | Trận đấu được phân tích |
| `content` | NVARCHAR(MAX) | Không | JSON hợp lệ | Nội dung phân tích dạng JSON |
| `input_snapshot` | NVARCHAR(MAX) | Không | JSON hợp lệ | Snapshot dữ liệu đầu vào |
| `ai_provider` | NVARCHAR(100) | Không | | AI Provider đã sử dụng |
| `is_current` | BIT | Không | DEFAULT 0 | Phiên bản đang hiển thị |
| `created_at` | DATETIME2 | Không | | Thời điểm tạo phiên bản |

**Cấu trúc content**

`content` phải giữ nguyên cấu trúc ba phần được UC09 yêu cầu:

1. Facts confirmed by data.
2. Data-based interpretations with reasons.
3. Cannot conclude due to missing data.

Backend phải kiểm tra:

- JSON có thể phân tích được.
- Đúng cấu trúc yêu cầu.
- Có đủ ba phần.
- Các dữ liệu quan trọng như đội bóng, tỷ số và sự kiện không sai lệch so với dữ liệu đầu vào.

Không ghép ba phần thành một đoạn văn bản duy nhất.

**Cấu trúc input_snapshot**

Lưu snapshot JSON của dữ liệu đã được sử dụng trong lần phân tích đó.

Backend phải xác thực JSON trước khi lưu.

Snapshot cần phản ánh dữ liệu đầu vào thực tế được dùng trong lần phân tích, bao gồm dữ liệu bổ sung nếu có và nếu được phép sử dụng.

**Ràng buộc một phiên bản hiện tại**

```sql
CREATE UNIQUE INDEX UX_AIAnalysisVersion_Current
ON AIAnalysisVersion(match_id)
WHERE is_current = 1;
```

Ràng buộc này bảo đảm mỗi Match có tối đa một phiên bản hiện tại.

**Quy trình tạo và chuyển phiên bản hiện tại**

Toàn bộ thao tác Database phải nằm trong cùng một transaction.

1. Backend nhận kết quả AI.
2. Kiểm tra JSON, cấu trúc ba phần và tính chính xác của các dữ liệu quan trọng.
3. Bắt đầu transaction.
4. Lưu phiên bản mới với `is_current = 0`.
5. Chuyển phiên bản hiện tại cũ thành `is_current = 0`, nếu có.
6. Chuyển phiên bản mới thành `is_current = 1`.
7. Commit transaction.
8. Nếu bất kỳ thao tác Database nào thất bại, rollback toàn bộ transaction.

Kết quả mong muốn:

| Tình huống | Kết quả |
|---|---|
| Toàn bộ thao tác thành công | Phiên bản mới trở thành phiên bản hiện tại |
| Lưu phiên bản mới thất bại | Không có phiên bản mới được lưu |
| Chuyển trạng thái thất bại | Rollback, phiên bản cũ vẫn hiện tại |
| Regenerate thất bại trước transaction | Không thay đổi dữ liệu hiện tại |
| Match chưa có phiên bản AI | Phiên bản mới được đánh dấu hiện tại khi transaction thành công |

Các phiên bản cũ được giữ lại, không ghi đè.

Backend cần xử lý xung đột nếu nhiều yêu cầu tạo hoặc regenerate cho cùng một Match xảy ra đồng thời. Filtered unique index bảo vệ tính duy nhất ở Database; Backend chịu trách nhiệm xử lý lỗi transaction tương ứng.

Không cần bảng lịch sử AI riêng. Các bản ghi trong `AIAnalysisVersion` chính là lịch sử các phiên bản.

### 2.6. SyncRun

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh lần đồng bộ |
| `competition_season_id` | BIGINT | Có | FK → CompetitionSeason.id | Mùa giải được đồng bộ; NULL nếu chạy ở phạm vi toàn hệ thống |
| `source_name` | NVARCHAR(100) | Không | | Nguồn dữ liệu |
| `status` | VARCHAR(30) | Không | CHECK | Trạng thái lần đồng bộ |
| `started_at` | DATETIME2 | Không | | Thời điểm bắt đầu |
| `ended_at` | DATETIME2 | Có | CHECK theo status | Thời điểm kết thúc |
| `total_records` | INT | Có | CHECK nếu có thì không âm | Tổng số bản ghi nhận được để xử lý |
| `processed_records` | INT | Không | DEFAULT 0, CHECK | Số bản ghi xử lý và lưu thành công |
| `failed_records` | INT | Không | DEFAULT 0, CHECK | Số bản ghi xử lý thất bại |
| `error_summary` | NVARCHAR(MAX) | Có | | Thông tin lỗi tổng hợp |

**Định nghĩa status**

| Giá trị | Phân loại | Ý nghĩa |
|---|---|---|
| `RUNNING` | Kỹ thuật tạm thời | Lần đồng bộ đang chạy |
| `SUCCESS` | Kết quả cuối | Toàn bộ phạm vi được xử lý và lưu thành công |
| `PARTIAL_SUCCESS` | Kết quả cuối | Một phần dữ liệu được xử lý và lưu thành công |
| `FAILED` | Kết quả cuối | Không có kết quả cập nhật hợp lệ được xác nhận |

`RUNNING` không phải trạng thái kết quả đồng bộ mới. Nó chỉ tồn tại trong lúc tiến trình chưa hoàn tất.

**Ràng buộc status**

```sql
CHECK (
    status IN (
        'RUNNING',
        'SUCCESS',
        'PARTIAL_SUCCESS',
        'FAILED'
    )
)
```

**Ràng buộc ended_at**

```sql
CHECK (
    (status = 'RUNNING' AND ended_at IS NULL)
    OR
    (
        status IN ('SUCCESS', 'PARTIAL_SUCCESS', 'FAILED')
        AND ended_at IS NOT NULL
    )
)
```

| Status | ended_at | Quy tắc |
|---|---|---|
| RUNNING | NULL | Lần chạy chưa kết thúc |
| SUCCESS | NOT NULL | Đã kết thúc thành công |
| PARTIAL_SUCCESS | NOT NULL | Đã kết thúc một phần |
| FAILED | NOT NULL | Đã kết thúc thất bại |

Khi bắt đầu chạy, hệ thống tạo `SyncRun` với `RUNNING`.

Khi kết thúc, hệ thống cập nhật status và `ended_at` tương ứng.

**Quy tắc đếm bản ghi**

| Trường hợp | total_records | processed_records | failed_records | status |
|---|---:|---:|---:|---|
| API trả về danh sách rỗng hợp lệ | 0 | 0 | 0 | SUCCESS |
| API không phản hồi trước khi nhận dữ liệu | NULL | 0 | 0 | FAILED |
| 100 bản ghi, xử lý thành công cả 100 | 100 | 100 | 0 | SUCCESS |
| 100 bản ghi, thành công 60, lỗi 40 | 100 | 60 | 40 | PARTIAL_SUCCESS |
| Có dữ liệu nhưng không có bản ghi nào được cập nhật hợp lệ | Theo dữ liệu nhận được | 0 | Theo dữ liệu xử lý thất bại | FAILED |

`processed_records` bao gồm cả những bản ghi được lấy và xử lý thành công nhưng nội dung không thay đổi.

Ràng buộc dữ liệu:

```sql
CHECK (total_records IS NULL OR total_records >= 0);

CHECK (processed_records >= 0);

CHECK (failed_records >= 0);
```

`error_summary` không được chứa API key, token, mật khẩu hoặc thông tin xác thực nhạy cảm. Backend phải loại bỏ hoặc che thông tin nhạy cảm trước khi lưu log.

Ba trường đếm là thuộc tính phục vụ vận hành và theo dõi. Chúng không phải yêu cầu bắt buộc phải hiển thị trên Dashboard theo UC12.

### 2.7. Country

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `code` | CHAR(2) | Không | UNIQUE | Mã quốc gia ISO 3166-1 alpha-2 |
| `name` | NVARCHAR(100) | Không | | Tên quốc gia |

Quy tắc:

- Mỗi quốc gia có một mã ISO 3166-1 alpha-2 duy nhất.
- Không lưu mã quốc gia theo tên do Football API tự đặt.
- Mã quốc gia do Football API cung cấp phải được Adapter ánh xạ sang ISO 3166-1 alpha-2 trước khi lưu. Ví dụ: PitchAPI trả `ENG` cho Premier League; hệ thống ánh xạ sang `GB` (`United Kingdom`) theo danh mục ISO, không lưu trực tiếp `ENG` vào `Country.code`. Mapping này thuộc Adapter, không tạo thêm bảng trong Revision 4.
- Country là danh mục dùng chung cho toàn hệ thống.
- Không tạo bản ghi Country trùng nhau do khác cách viết tên.
- Quốc gia được sử dụng để phân loại Competition và làm
  quốc gia ưu tiên của User.

**Quy tắc quốc gia ưu tiên:**

- preferred_country_id xác định quốc gia mà User muốn ưu tiên
  khi hiển thị thông tin bóng đá.
- Giá trị có thể NULL.
- Quốc gia ưu tiên không giới hạn các giải đấu User được xem.
- User có thể xem và theo dõi giải đấu của các quốc gia khác.
- Hệ thống sử dụng quốc gia ưu tiên để sắp xếp và đề xuất
  giải đấu quốc nội phù hợp.
- Không dùng địa chỉ IP làm nguồn dữ liệu chính để ghi đè
  lựa chọn quốc gia của User.

**Quy tắc CompetitionSeason:**

- Mỗi Match phải thuộc đúng một CompetitionSeason.
- Match không được tồn tại độc lập với giải đấu và mùa giải.
- Một Team có thể xuất hiện trong nhiều Match thuộc
  các CompetitionSeason khác nhau.
- Không nhân bản Team khi Team tham gia giải đấu khác.
- AIAnalysisVersion tiếp tục liên kết với Match;
  không cần thêm competition_season_id vào AIAnalysisVersion.

- SyncRun có competition_season_id khi lần chạy đồng bộ
  dữ liệu của một mùa giải cụ thể.
- competition_season_id có thể NULL đối với các lần chạy
  đồng bộ hoặc kiểm tra dữ liệu ở phạm vi toàn hệ thống.
- Một SyncRun chỉ đại diện cho một CompetitionSeason
  trong trường hợp đồng bộ giải đấu.
- Không gộp nhiều giải đấu vào một SyncRun nếu cần theo dõi
  kết quả đồng bộ riêng từng giải.

### 2.8. Competition

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `country_id` | BIGINT | Có | FK → Country.id | Quốc gia của giải đấu |
| `external_id` | NVARCHAR(100) | Không | UNIQUE theo source | ID giải đấu từ nguồn |
| `source_name` | NVARCHAR(100) | Không | | Nguồn dữ liệu |
| `name` | NVARCHAR(200) | Không | | Tên giải đấu |
| `type` | VARCHAR(30) | Không | CHECK | Loại giải đấu; UNKNOWN khi provider không phân loại |
| `country_code` | NVARCHAR(3) | Có | | Mã quốc gia nguyên gốc từ provider |
| `free_tier_available` | BIT | Có | | Provider đánh dấu giải có trong gói Free hay không |

Ràng buộc duy nhất:

UNIQUE (source_name, external_id)

Các giá trị type dự kiến:

- DOMESTIC_LEAGUE
- DOMESTIC_CUP
- CONTINENTAL
- INTERNATIONAL
- UNKNOWN

Quy tắc:

- Competition đại diện cho một giải đấu, không đại diện cho một mùa.
- Một Competition có thể có nhiều CompetitionSeason.
- country_id được NULL nếu giải đấu không thuộc một quốc gia
  cụ thể.
- Không dùng tên giải đấu làm định danh duy nhất.
- external_id phải được xác định theo source_name.
- Backend chịu trách nhiệm mapping dữ liệu Competition
  từ Football API vào mô hình nội bộ.
- Không ánh xạ `country_code` provider vào `Country.code` nếu chưa có bảng mapping đã xác minh.

### 2.9. CompetitionSeason

| Thuộc tính | Kiểu dữ liệu | NULL? | Ràng buộc | Ý nghĩa |
|---|---|---|---|---|
| `id` | BIGINT IDENTITY | Không | PK | Định danh nội bộ |
| `competition_id` | BIGINT | Không | FK → Competition.id | Giải đấu |
| `season` | NVARCHAR(30) | Không | | Nhãn mùa giải |
| `external_season_id` | NVARCHAR(100) | Có | | ID mùa giải từ nguồn |
| `start_date` | DATE | Có | | Ngày bắt đầu mùa |
| `end_date` | DATE | Có | | Ngày kết thúc mùa |
| `is_active` | BIT | Không | DEFAULT 0, tối đa một mùa/Competition | Admin bật đồng bộ mùa này |

Ràng buộc duy nhất:

UNIQUE (competition_id, season)

Quy tắc:

- Một Competition có thể có nhiều CompetitionSeason.
- Mỗi CompetitionSeason thuộc đúng một Competition.
- season là nhãn mùa giải theo dữ liệu nguồn, ví dụ 2026/2027.
- external_season_id lưu định danh mùa giải nếu nguồn cung cấp.
- start_date và end_date có thể NULL nếu nguồn không cung cấp.
- Không tự suy diễn ngày bắt đầu hoặc kết thúc mùa giải.
- is_active biểu thị CompetitionSeason được Admin bật để đồng bộ.
- Mỗi Competition chỉ có tối đa một CompetitionSeason
  được đánh dấu is_active = 1.


---

## 3. Ràng buộc và Index

| STT | Thực thể | Ràng buộc | Mục đích |
|---|---|---|---|
| 1 | User | UNIQUE(email) sau chuẩn hóa | Không trùng email đăng nhập |
| 2 | User | FK `preferred_country_id` → Country.id, cho phép NULL | Quốc gia ưu tiên tùy chọn |
| 3 | User | CHECK role thuộc USER, ADMIN | Giới hạn quyền |
| 4 | Team | UNIQUE(source_name, external_id) | Không trùng ID đội trong cùng nguồn |
| 5 | Match | UNIQUE(source_name, external_id) | Không trùng ID trận trong cùng nguồn |
| 6 | Match | FK `competition_season_id` → CompetitionSeason.id, NOT NULL | Mỗi trận thuộc đúng một mùa giải |
| 7 | Match | CHECK home_team_id khác away_team_id | Hai đội khác nhau |
| 8 | Match | CHECK tỷ số cùng NULL hoặc cùng không âm | Bảo đảm dữ liệu tỷ số hợp lệ |
| 9 | Match | CHECK duration_minutes NULL hoặc lớn hơn 0 | Bảo đảm thời lượng hợp lệ |
| 10 | FollowedTeam | UNIQUE(user_id, team_id) | Chống theo dõi trùng |
| 11 | AIAnalysisVersion | Filtered UNIQUE theo match_id khi is_current = 1 | Một phiên bản hiện tại tối đa mỗi trận |
| 12 | SyncRun | FK `competition_season_id` → CompetitionSeason.id, cho phép NULL | Gắn lần đồng bộ với mùa giải nếu có |
| 13 | SyncRun | CHECK status thuộc các giá trị hợp lệ | Kiểm soát trạng thái đồng bộ |
| 14 | SyncRun | CHECK các trường đếm không âm | Không lưu số lượng âm |
| 15 | SyncRun | CHECK quan hệ giữa status và ended_at | Trạng thái kết thúc phải có thời điểm kết thúc |
| 16 | Competition | UNIQUE(source_name, external_id) | Không trùng giải đấu trong cùng nguồn |
| 17 | CompetitionSeason | UNIQUE(competition_id, season) | Không trùng mùa trong cùng giải |
| 18 | CompetitionSeason | Filtered UNIQUE(competition_id) khi is_active = 1 | Mỗi giải có tối đa một mùa được chọn làm hiện hành |

**Các index phục vụ truy vấn**

Các index sau được đề xuất theo truy vấn dự kiến, cần đối chiếu execution plan khi triển khai:

- Match theo `competition_season_id`, `match_time` để lọc trận theo mùa và sắp xếp kickoff.
- Match theo `home_team_id`, `match_time` và `away_team_id`, `match_time` để tra trận của một Team.
- FollowedTeam theo `user_id`.
- AIAnalysisVersion theo `match_id`, `created_at`.
- SyncRun theo `competition_season_id`, `started_at` và `status`, `ended_at`.
- CompetitionSeason theo `competition_id`, `is_active`.

Không tạo index một cách máy móc nếu chưa có truy vấn thực tế tương ứng. Các FK phải được tạo đầy đủ; UNIQUE và filtered UNIQUE cần được triển khai bằng constraint/index phù hợp với SQL Server.

---

## 4. Quy tắc thời gian và đồng bộ

### 4.1. Ba loại thời gian đồng bộ

| Khái niệm | Thuộc tính | Quy tắc |
|---|---|---|
| Nội dung thay đổi | `Team.content_changed_at`, `Match.content_changed_at` | Chỉ cập nhật khi nội dung thay đổi thực sự |
| Đồng bộ bản ghi thành công | `Team.last_synced_at`, `Match.last_synced_at` | Cập nhật khi bản ghi được xử lý thành công, kể cả không thay đổi |
| Đồng bộ toàn phần thành công gần nhất | `SyncRun.ended_at` của bản ghi SUCCESS mới nhất | Lấy từ lần chạy SUCCESS mới nhất |

Khi tạo bản ghi Team hoặc Match mới:

- `content_changed_at` được khởi tạo bằng thời điểm nội dung ban đầu được ghi nhận.
- `last_synced_at` được khởi tạo theo thời điểm đồng bộ và xử lý thành công lần đầu.

Không tạo `RecordSyncInfo`.

### 4.2. Phân biệt started_at và ended_at

| Khái niệm | Nguồn dữ liệu | Ý nghĩa |
|---|---|---|
| Thời điểm bắt đầu mỗi lần chạy | `SyncRun.started_at` | Thời điểm lần đồng bộ bắt đầu |
| Thời điểm kết thúc mỗi lần chạy | `SyncRun.ended_at` | Thời điểm lần đồng bộ kết thúc, bất kể kết quả |
| Đồng bộ toàn phần thành công gần nhất | `SyncRun.ended_at` của bản ghi `SUCCESS` mới nhất | Thời điểm kết thúc lần đồng bộ thành công toàn phần gần nhất |

Ví dụ:

| Lần chạy | Status | ended_at |
|---|---|---|
| 01/11 | SUCCESS | 01/11 10:00 |
| 02/11 | PARTIAL_SUCCESS | 02/11 10:00 |
| 03/11 | FAILED | 03/11 10:00 |

Trong ví dụ này, thời điểm đồng bộ toàn phần thành công gần nhất vẫn là 01/11 10:00, không phải 03/11 10:00.

Quy tắc truy vấn:

```sql
SELECT TOP 1 ended_at
FROM SyncRun
WHERE status = 'SUCCESS'
ORDER BY ended_at DESC;
```

### 4.3. Quy ước múi giờ

Tất cả timestamp được lưu trong Database theo UTC. Khi hiển thị, hệ thống chuyển sang UTC+7.

| Thực thể | Thuộc tính | Quy tắc |
|---|---|---|
| Team | `last_synced_at` | UTC |
| Team | `content_changed_at` | UTC |
| Match | `match_time` | UTC |
| Match | `last_synced_at` | UTC |
| Match | `content_changed_at` | UTC |
| FollowedTeam | `created_at` | UTC |
| AIAnalysisVersion | `created_at` | UTC |
| SyncRun | `started_at` | UTC |
| SyncRun | `ended_at` | UTC |

Không có trường timestamp nào trong sáu thực thể được lưu theo giờ địa phương.

Với SQL Server, `DATETIME2` không tự lưu thông tin múi giờ. Vì vậy:

- Backend phải thống nhất quy ước UTC khi ghi và đọc dữ liệu.
- Không được tùy tiện ghi giờ máy chủ địa phương vào các cột này.
- Việc chuyển đổi UTC sang UTC+7 chỉ thực hiện khi hiển thị hoặc xử lý theo múi giờ người dùng.

---

## 5. Các quy tắc nghiệp vụ và kỹ thuật liên quan

### 5.1. Dữ liệu bóng đá

- Database lưu dữ liệu theo mô hình nội bộ, không phụ thuộc trực tiếp vào cấu trúc JSON của Football API.
- `external_id` là ID từ nguồn dữ liệu.
- `source_name` xác định nguồn cung cấp.
- Một cặp `source_name` và `external_id` là duy nhất trong từng loại dữ liệu Team hoặc Match.
- Backend chịu trách nhiệm mapping trạng thái từ API sang trạng thái nội bộ.
- Không tự tạo dữ liệu cho những trường mà nguồn không cung cấp.

### 5.2. AI Analysis

- AI Provider không được truy cập Database trực tiếp.
- Backend truy vấn và chuẩn bị dữ liệu, gửi cho AI, nhận kết quả, kiểm tra và lưu.
- Chỉ trận đấu đã kết thúc và có đủ dữ liệu bắt buộc mới được tạo phân tích.
- Dữ liệu bắt buộc theo UC09 gồm hai đội, tỷ số, trạng thái kết thúc và thời điểm trận đấu (`match_time`). Thời lượng (`duration_minutes`) là dữ liệu tùy chọn.
- Nếu thiếu dữ liệu bắt buộc, không gọi AI và không lưu phiên bản mới.
- Nếu AI trả kết quả sai cấu trúc hoặc sai dữ liệu quan trọng, không lưu phiên bản mới.
- Regenerate tạo phiên bản mới, không ghi đè phiên bản cũ.
- Guest/User chỉ xem phiên bản hiện tại.

### 5.3. Đồng bộ

- Database là nguồn dữ liệu chính.
- Cache chỉ đóng vai trò tăng tốc truy vấn.
- Đồng bộ có ba kết quả cuối: `SUCCESS`, `PARTIAL_SUCCESS`, `FAILED`.
- Phản hồi API rỗng hợp lệ được xem là đồng bộ thành công.
- API lỗi không được cập nhật thời điểm đồng bộ thành công toàn phần gần nhất.
- Không tự động xóa dữ liệu cũ chỉ vì API trả về danh sách rỗng.
- Cache lỗi không làm mất dữ liệu đã lưu trong Database.
- Mỗi lần đồng bộ dữ liệu trận đấu được xác định theo
    CompetitionSeason cụ thể.
- MVP hỗ trợ nhiều CompetitionSeason được Admin chọn để đồng bộ; không mặc định bật toàn bộ catalog.
- Kiến trúc cho phép cấu hình nhiều CompetitionSeason
  trong các phiên bản sau.
- Dữ liệu Match phải được gắn với CompetitionSeason
  trước khi lưu.
- Team được dùng chung giữa các CompetitionSeason.
- Không nhân bản Team khi đồng bộ từ giải đấu khác.
- Việc mở rộng số lượng giải đấu không được làm thay đổi
  định danh nội bộ của Team đã tồn tại.

### 5.4. Xóa dữ liệu

Chưa chốt chính sách cascade delete.

Không tự động thiết lập cascade delete cho các quan hệ. Chính sách xóa cần được quyết định khi thiết kế chi tiết Database và xử lý vòng đời dữ liệu.

---

## 6. Các điểm cần kiểm chứng trước khi triển khai

Các điểm sau vẫn đang chờ xác minh. Chúng không làm thay đổi cấu trúc chín thực thể và chín nhóm quan hệ của Revision 4.

### 6.1. Team profile – UC08

Cần đối chiếu trường thực tế Football API cung cấp với nội dung hồ sơ đội bóng được Product Scope yêu cầu.

Chưa tự thêm logo, sân vận động, quốc gia hoặc huấn luyện viên khi chưa có căn cứ từ API và yêu cầu nghiệp vụ.

### 6.2. Match status – UC07

Cần chốt danh sách trạng thái nội bộ và mapping từ Football API trong UC07 trước khi thiết kế CHECK constraint cho `Match.status`.

### 6.3. Football API duration – UC09

`duration_minutes` được thiết kế nullable và là dữ liệu tùy chọn khi tạo phân tích UC09. Nếu Football API không cung cấp thời lượng có nguồn xác thực, Backend truyền `null` cho AI; AI phải ghi nhận thời lượng chưa xác định và không được tự suy diễn.

Không tự suy luận thời lượng từ thời điểm bắt đầu và kết thúc trận đấu.

---

## 7. Trạng thái phê duyệt

| Hạng mục | Trạng thái Revision 4 |
|---|---|
| Sáu thực thể nền tảng từ v3 | Giữ lại; User, Match và SyncRun được điều chỉnh |
| Country, Competition, CompetitionSeason | NEW – cần review |
| Chín thực thể chính | DRAFT – Awaiting Review |
| Chín nhóm quan hệ | DRAFT – Awaiting Review |
| User.preferred_country_id | DRAFT – nullable FK tới Country |
| Match.competition_season_id | DRAFT – NOT NULL FK tới CompetitionSeason |
| SyncRun.competition_season_id | DRAFT – nullable FK tới CompetitionSeason |
| Unique/filtered unique và query indexes v4 | DRAFT – cần đối chiếu SQL Server |
| Team dùng chung giữa các giải và mùa | DRAFT – không tạo CompetitionTeam |
| Ba loại thời gian đồng bộ và quy ước UTC từ v3 | Giữ nguyên |
| `content_changed_at` NOT NULL | Giữ nguyên quyết định v3 |
| MatchEvent, MatchLineup, MatchStatistic | Tiếp tục nằm ngoài ERD chính |

**Kết luận review:**

- Revision 4 mở rộng mô hình từ sáu lên chín thực thể và từ năm lên chín nhóm quan hệ.
- Revision 4 chưa được APPROVED; không được coi các thay đổi mới là baseline triển khai trước khi Project Owner review.
- Các quy tắc ổn định từ v3 như chuẩn hóa email, transaction AI, SyncRun lifecycle và UTC được giữ lại nếu không mâu thuẫn với Revision 4.
- Các điểm phụ thuộc Football API vẫn cần xác minh trước khi triển khai chức năng liên quan.
- Không mở rộng F04 sang Events, Lineups hoặc Statistics chỉ vì ERD có thể mở rộng trong tương lai.

---

## 8. Lịch sử phiên bản

| Revision | Nội dung |
|---|---|
| v1 | Đề xuất ERD và Data Dictionary ban đầu |
| v2 | Chỉnh sửa ràng buộc Match, JSON AI, SyncRun, timestamp và định danh theo nguồn |
| v3 | Hoàn thiện transaction AI, quy tắc ended_at, CHECK status và UTC toàn hệ thống |
| v4 | Mở rộng lên 9 thực thể và 9 nhóm quan hệ; bổ sung Country, Competition, CompetitionSeason; gắn User với quốc gia ưu tiên, Match và SyncRun với CompetitionSeason; giữ Team dùng chung; MVP vẫn chỉ đồng bộ một CompetitionSeason |
| v4.1 | Lưu country_code và free_tier_available từ catalog provider; làm rõ is_active là lựa chọn đồng bộ của Admin; hỗ trợ catalog nhiều giải/mùa mà không đổi quan hệ Match–CompetitionSeason |
| v4.2 | Lưu được trận chỉ có ngày thi đấu; đánh dấu riêng khi provider chưa công bố giờ kickoff để giao diện không hiển thị giờ suy đoán |