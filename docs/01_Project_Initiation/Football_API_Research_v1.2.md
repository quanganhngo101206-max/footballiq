# FOOTBALL API RESEARCH
## FOOTBALL IQ – Technical Research

**Document Version:** 1.2  
**Document Status:** Draft – Awaiting Licensing Verification and Final Provider Decision  
**Ngày nghiên cứu/cập nhật:** 2026-11-02  
**Tài liệu liên quan:** Project Charter v1.4; Product Scope v0.6

---

## 1. Tiêu chí đánh giá

Việc lựa chọn Football API phải dựa trên nhu cầu thực tế của MVP, không chỉ dựa vào số lượng endpoint hoặc độ phong phú của dữ liệu.

| # | Tiêu chí | Lý do |
|---|---|---|
| C1 | **Dữ liệu bắt buộc có sẵn** | Fixtures, kết quả, trạng thái trận đấu → F02, F03 |
| C2 | **Sự kiện trận đấu** | Bàn thắng, thẻ phạt, thay người → dữ liệu bổ sung cho F06 |
| C3 | **Đội hình (lineups)** | Đội hình xuất phát, dự bị → dữ liệu tùy chọn cho F03, F06 |
| C4 | **Gói miễn phí tồn tại và dùng được** | Ngân sách MVP hiện tại là 0 đồng cho API dữ liệu |
| C5 | **Giới hạn request đủ dùng** | Phải đủ cho đồng bộ dữ liệu và vận hành MVP |
| C6 | **Quyền lưu trữ và hiển thị công khai** | Điều kiện bắt buộc trước khi đưa dữ liệu lên sản phẩm công khai |
| C7 | **Coverage giải/mùa** | Cần catalog provider; xác minh coverage và quyền sử dụng theo từng mùa, không cam kết bao phủ toàn cầu |
| C8 | **Tài liệu rõ ràng, dễ tích hợp Java** | REST JSON là yêu cầu tối thiểu; không bắt buộc phải có Java SDK |
| C9 | **Thống kê đội** | Dữ liệu tùy chọn, có thể nâng chất lượng phân tích AI |
| C10 | **Thống kê cầu thủ** | Không bắt buộc trong MVP; xem xét ở phiên bản sau |

**Nguyên tắc đánh giá:**
- Phân biệt thông tin được mô tả trong tài liệu nhà cung cấp với dữ liệu đã gọi thử thành công.
- Không xem việc API có endpoint là bằng chứng endpoint đó trả đủ dữ liệu cho mọi giải đấu/trận đấu.
- Không xem gói miễn phí hoặc SDK có giấy phép mở là bằng chứng dữ liệu bóng đá được phép sử dụng công khai.
- Quyền sử dụng dữ liệu là tiêu chí chặn: chưa xác minh được quyền phù hợp thì chưa được chốt API cho sản phẩm thật.

---

## 2. Ứng viên được xem xét

Các nhà cung cấp được đưa vào nghiên cứu:

1. **football-data.org**
2. **API-Football (API-Sports)**
3. **PitchAPI**
4. **TheSportsDB**
5. **Sportmonks**

Các ứng viên khác như TheStatsAPI, Sportradar và SportsDataIO không được ưu tiên trong phạm vi MVP hiện tại do mô hình giá, tính chất enterprise hoặc giới hạn gói dùng thử được ghi nhận trong nghiên cứu ban đầu. Các thông tin về giá và điều kiện gói có thể thay đổi, cần kiểm tra lại trước khi ra quyết định mua dịch vụ.

---

## 3. Phân tích từng ứng viên

### 3.1. football-data.org

**Tổng quan:** Nhà cung cấp dữ liệu bóng đá có API REST, thường được sử dụng cho các dự án học tập và ứng dụng theo dõi giải đấu.

| Tiêu chí | Kết quả nghiên cứu hiện tại |
|---|---|
| **Gói miễn phí** | Có |
| **Giới hạn request** | Tài liệu nghiên cứu ban đầu ghi nhận 10 req/phút; cần kiểm tra lại trên trang pricing hiện hành trước khi triển khai |
| **Giải đấu miễn phí** | Tài liệu ban đầu liệt kê một số giải lớn như Premier League, Bundesliga, La Liga, Serie A, Ligue 1 và UEFA Champions League; cần kiểm tra coverage theo mùa giải |
| **Fixtures/kết quả** | Có theo phạm vi giải đấu và coverage của nhà cung cấp |
| **Trạng thái trận** | Có các trạng thái trận đấu; độ cập nhật thực tế cần kiểm thử |
| **Sự kiện trận** | Tài liệu ban đầu ghi nhận không có trong gói miễn phí; chưa được kiểm thử lại trong đợt cập nhật này |
| **Lineups** | Tài liệu ban đầu ghi nhận không có trong gói miễn phí; chưa được kiểm thử lại |
| **Thống kê đội/cầu thủ** | Tài liệu ban đầu ghi nhận hạn chế hoặc không có ở gói miễn phí; cần đối chiếu coverage hiện hành |
| **Live scores** | Phạm vi và độ trễ phụ thuộc gói; thông tin giá/gói cũ cần xác minh lại |
| **Lưu trữ dữ liệu** | Cần đối chiếu điều khoản sử dụng hiện hành |
| **Hiển thị công khai/thương mại** | Chưa xác minh đầy đủ quyền sử dụng cho FOOTBALL IQ |
| **Định dạng** | REST JSON |
| **Tích hợp Java** | Có thể tích hợp qua HTTP client thông thường |

**Điểm mạnh:**
- REST API tương đối đơn giản, phù hợp để tích hợp bằng Java.
- Có dữ liệu fixtures và kết quả cho một số giải đấu quen thuộc.
- Có thể là lựa chọn cho một ứng dụng lịch thi đấu cơ bản nếu coverage đáp ứng.

**Điểm yếu/rủi ro:**
- Các dữ liệu sự kiện, lineups và thống kê cần được xác minh theo gói và giải đấu cụ thể.
- Nếu gói miễn phí không cung cấp sự kiện trận, giá trị đầu vào cho AI phân tích sau trận sẽ hạn chế.
- Quyền lưu trữ và hiển thị dữ liệu công khai chưa được xác minh trong tài liệu này.

**Đánh giá:** Chưa phải ứng viên ưu tiên cho MVP có F06. Có thể xem xét lại nếu chỉ cần fixtures/kết quả hoặc nếu nhà cung cấp xác nhận coverage và quyền sử dụng phù hợp.

---

### 3.2. API-Football (API-Sports)

**Tổng quan:** API bóng đá có nhiều endpoint, bao gồm fixtures, events, lineups, statistics và dữ liệu cầu thủ. Dữ liệu được phân chia theo giải đấu, mùa giải và coverage cụ thể.

| Tiêu chí | Kết quả nghiên cứu hiện tại |
|---|---|
| **Gói miễn phí** | Có |
| **Giới hạn request** | 100 req/ngày ở gói Free theo thông tin pricing đã nghiên cứu |
| **Giải đấu** | Có nhiều giải đấu; khả năng truy cập dữ liệu phụ thuộc mùa giải và coverage |
| **Fixtures/kết quả** | Có |
| **Trạng thái trận** | Có; tuy nhiên không phải mọi giải đấu đều có cập nhật live như nhau |
| **Sự kiện trận** | Có endpoint events |
| **Lineups** | Có endpoint lineups; thời điểm có dữ liệu phụ thuộc giải đấu và trận đấu |
| **Thống kê đội** | Có endpoint fixture statistics, tùy coverage |
| **Thống kê cầu thủ** | Có endpoint fixture players, tùy coverage |
| **Live scores** | Có ở các giải đấu được hỗ trợ; không được giả định mọi giải đều cập nhật như nhau |
| **Lưu trữ/cache** | Phải tuân thủ điều khoản sử dụng và giới hạn của nhà cung cấp |
| **Hiển thị công khai/thương mại** | **Rủi ro lớn:** Terms of Service không cấp sẵn quyền xuất bản dữ liệu trên website/app/sản phẩm của người dùng. Người dùng phải tự đảm bảo có quyền cần thiết từ chủ thể nắm giữ quyền dữ liệu |
| **Định dạng** | REST JSON |
| **Tích hợp Java** | Có thể tích hợp qua HTTP client thông thường |

**Lưu ý về quota:**
- Gói Free có giới hạn 100 request/ngày.
- Endpoint `/status` không tính vào quota request hằng ngày theo tài liệu nhà cung cấp đã nghiên cứu.
- Có response headers để kiểm tra giới hạn và số request còn lại.
- Không nên tính quota theo giả định cứng rằng mỗi trận luôn cần bốn request độc lập. Endpoint fixtures có thể truy vấn nhiều fixture ID và trả thêm các nhóm dữ liệu liên quan như events, lineups, statistics hoặc players tùy tham số hỗ trợ.
- Coverage phải được kiểm tra qua endpoint leagues/seasons và các cờ coverage tương ứng. Một giải đấu có trong danh sách không đồng nghĩa mọi loại dữ liệu đều có sẵn.
- Dữ liệu lineups thường xuất hiện trước trận nếu giải đấu hỗ trợ, nhưng thời điểm và mức độ đầy đủ có thể khác nhau.

**Điểm mạnh:**
- Bộ endpoint phong phú, bao phủ phần lớn nhu cầu kỹ thuật dự kiến.
- Có thể lấy fixtures, kết quả, events, lineups và thống kê.
- Tài liệu REST phù hợp để tích hợp với Spring Boot/Java.
- Có thể thiết kế đồng bộ theo lô và cache vào database để hạn chế request.

**Điểm yếu/rủi ro:**
- 100 req/ngày là giới hạn đáng kể, đặc biệt khi cần đồng bộ nhiều trận hoặc nhiều giải đấu.
- Coverage không đồng nhất giữa các giải đấu và mùa giải.
- **Vấn đề quyền sử dụng dữ liệu là blocker:** điều khoản không tự cấp quyền xuất bản dữ liệu trên sản phẩm của người dùng. Không được suy luận rằng có API key hoặc gói miễn phí đồng nghĩa được phép hiển thị công khai.
- Chưa thực hiện kiểm thử trực tiếp API-Football bằng Postman trong đợt nghiên cứu này.

**Đánh giá:** Có năng lực kỹ thuật tốt nhưng chưa thể đề xuất làm nguồn dữ liệu cho sản phẩm công khai nếu chưa có xác nhận quyền sử dụng bằng văn bản. Không nên chọn chỉ vì API có nhiều endpoint.

---

### 3.3. PitchAPI

**Tổng quan:** API bóng đá cung cấp dữ liệu trận đấu, sự kiện, đội hình và các nhóm dữ liệu phân tích. Tài liệu tại thời điểm nghiên cứu mô tả gói Free với phạm vi 77 giải đấu và lịch sử dữ liệu từ năm 2021. Con số này không phải cam kết coverage cho mọi mùa, loại dữ liệu hoặc mọi giải trên thế giới. PitchAPI hỗ trợ REST JSON; SDK chính thức được ghi nhận cho Python và TypeScript, nhưng Java có thể gọi REST API trực tiếp.

#### 3.3.1. Thông tin theo tài liệu nhà cung cấp

| Tiêu chí | Kết quả nghiên cứu hiện tại |
|---|---|
| **Gói miễn phí** | Có |
| **Giới hạn request** | Tài liệu mô tả unlimited requests; có cơ chế fair-use/burst guard. Khi vượt ngưỡng có thể nhận HTTP 429 và `Retry-After`. Không thấy quota ngày/phút cố định được công bố trong tài liệu đã kiểm tra |
| **Số giải đấu** | 77 giải đấu theo tài liệu hiện hành đã nghiên cứu |
| **Fixtures/lịch thi đấu** | Có. Endpoint hỗ trợ `status=upcoming`; `status=all` có thể trả trận đã đấu và sắp diễn ra |
| **Kết quả** | Có |
| **Trạng thái trận** | Có thông tin trạng thái trong dữ liệu trận; chưa xác minh khả năng live-score đáng tin cậy |
| **Sự kiện trận** | Có endpoint events |
| **Lineups** | Có endpoint lineups; có thể có predicted hoặc confirmed lineup, cần đọc trường xác nhận |
| **Thống kê đội/cầu thủ** | Có các endpoint stats/analytics; mức độ sẵn có phụ thuộc trận đấu và nguồn dữ liệu |
| **Lịch sử** | Tài liệu mô tả dữ liệu từ năm 2021 |
| **Lưu trữ/cache** | Chưa xác minh quyền lưu trữ và thời hạn lưu trữ |
| **Hiển thị công khai/thương mại** | Chưa xác minh; tài liệu API/SDK không đủ để kết luận quyền dữ liệu |
| **Định dạng** | REST JSON |
| **Tích hợp Java** | Có thể gọi REST API qua Spring `WebClient`, `RestClient` hoặc HTTP client tương đương |

**Lưu ý về fixtures:**
- `GET /v1/date/{date}?status=upcoming` được tài liệu mô tả để lấy các trận sắp diễn ra theo ngày.
- `GET /v1/leagues/{id}/matches?status=upcoming` lấy các trận sắp diễn ra của giải đấu.
- `status=all` có thể trả cả trận đã diễn ra và sắp diễn ra.
- Nếu không truyền status, mặc định có thể chỉ trả các trận đã diễn ra.
- Vì vậy, nhận định cũ trong v1.0 rằng PitchAPI không có fixtures là **không chính xác** và đã được sửa trong phiên bản này.
- Catalog provider không đồng nghĩa mọi mùa có coverage trận đấu; không được diễn giải danh sách này là bao phủ mọi giải trên thế giới. Coverage và quyền lưu trữ/hiển thị cần xác minh riêng trước khi bật đồng bộ.

#### 3.3.2. Kết quả kiểm thử trực tiếp bằng Postman

**Trạng thái:** Đã kiểm thử thành công một số endpoint bằng API key riêng của dự án. Không ghi API key vào tài liệu.

| Endpoint | Kết quả kiểm thử | Dữ liệu quan sát được |
|---|---|---|
| `GET /v1/leagues` | **HTTP 200** | Danh sách giải đấu, ID, mùa giải và thông tin `is_free` |
| `GET /v1/leagues/l_4WFCIZ/matches?season=2025/2026&status=all` | **HTTP 200** | Danh sách trận Premier League mùa 2025/2026, gồm trận đã đấu |
| `GET /v1/matches/m_1t3Zja` | **HTTP 200** | Thông tin trận, giải đấu, mùa giải, hai đội, ngày/giờ UTC, trạng thái, tỷ số, vòng đấu, trọng tài và sân vận động |
| `GET /v1/matches/m_1t3Zja/events` | **HTTP 200** | Mảng sự kiện gồm bàn thắng, thẻ vàng và thay người; có phút thi đấu, đội, cầu thủ và một số thông tin tỷ số |
| `GET /v1/matches/m_1t3Zja/lineups` | **HTTP 200** | Đội hình hai đội, sơ đồ, HLV, cầu thủ đá chính/dự bị, số áo, vị trí và tọa độ trên sơ đồ |

**Thông tin mẫu đã kiểm thử:**
- Giải đấu: English Premier League.
- League ID: `l_4WFCIZ`.
- Season: `2025/2026`.
- Trận mẫu: Liverpool vs AFC Bournemouth.
- Match ID: `m_1t3Zja`.
- Trận mẫu thuộc vòng 1, ngày `2025-08-15`, trạng thái `finished`, tỷ số 4–2.
- Match detail có `time_utc`, `status`, `score_home`, `score_away`, thông tin hai đội và sân vận động.
- Events trả về các loại sự kiện như `goal`, `yellowcard`, `substitution`.
- Với substitution, payload mẫu sử dụng `player` cho cầu thủ rời sân và `sub_in_player` cho cầu thủ vào sân.
- Một số event có `player.position_id = null`. Vì vậy không được giả định sự kiện nào cũng có đầy đủ vị trí cầu thủ.
- Lineups của trận mẫu có `confirmed = true` cho cả hai đội, kèm formation, coach, starters và subs. Đây là kết quả của trận mẫu, không phải cam kết rằng mọi trận đều có lineups confirmed.
- Tọa độ cầu thủ trong đội hình được trả về qua các trường như `pitch_x`, `pitch_y`; cầu thủ dự bị trong mẫu có tọa độ 0,0.

**Các endpoint chưa kiểm thử trực tiếp:**
- `/v1/matches/{id}/stats`.
- Các endpoint advanced analytics.
- Endpoint lịch fixtures theo ngày với `status=upcoming`.
- Các trường hợp trận không có analytics hoặc coverage không đầy đủ.

Tài liệu nhà cung cấp mô tả một số endpoint analytics có thể trả lỗi như `ANALYTICS_UNAVAILABLE` khi trận đấu tồn tại nhưng không có dữ liệu phân tích. Các trường không có dữ liệu có thể bị lược bỏ hoặc trả `null`; không được tự động coi `null` là 0.

#### 3.3.3. Đánh giá

**Điểm mạnh:**
- Đã kiểm thử thành công các chức năng kỹ thuật quan trọng cho MVP: danh sách giải đấu, danh sách trận, chi tiết trận, sự kiện và đội hình.
- Có fixtures sắp diễn ra theo tài liệu; khắc phục điểm thiếu nghiêm trọng được ghi trong v1.0.
- Gói Free được tài liệu mô tả có 77 giải đấu tại thời điểm nghiên cứu và unlimited requests, dù vẫn có cơ chế chống burst/fair-use. Coverage theo mùa và quyền sử dụng phải tiếp tục được xác minh.
- REST JSON có thể tích hợp trực tiếp với Java mà không cần SDK Java.
- Events và lineups có thể làm dữ liệu bổ sung cho F03/F06.

**Điểm yếu/rủi ro:**
- Quyền hiển thị công khai, thương mại, lưu trữ và sử dụng dữ liệu để tạo AI analysis chưa được xác minh bằng văn bản.
- Chưa kiểm thử stats/advanced analytics.
- Chưa xác minh live-score và độ trễ cập nhật thực tế.
- Cơ chế giới hạn fair-use chưa được mô tả thành quota cố định rõ ràng.
- Không được coi dữ liệu có trong một trận mẫu là bằng chứng coverage đầy đủ cho toàn bộ Premier League hoặc 77 giải đấu.

**Đánh giá:** Hiện là ứng viên có bằng chứng kỹ thuật thực tế tốt nhất cho MVP trong phạm vi kiểm thử đã thực hiện. Tuy nhiên, đây chưa phải lựa chọn cuối cùng vì quyền sử dụng dữ liệu vẫn chưa được xác minh.

---

### 3.4. TheSportsDB

**Tổng quan:** Nguồn dữ liệu thể thao có đóng góp từ cộng đồng, hỗ trợ nhiều môn thể thao và giải đấu.

| Tiêu chí | Kết quả nghiên cứu hiện tại |
|---|---|
| **Gói miễn phí** | Có hình thức sử dụng miễn phí/test theo thông tin nghiên cứu ban đầu |
| **Giới hạn request** | Thông tin 30 req/phút trong bản nghiên cứu ban đầu; cần xác minh lại |
| **Fixtures/kết quả** | Có một số dữ liệu |
| **Sự kiện trận** | Phạm vi và độ đầy đủ cần kiểm tra |
| **Lineups** | Chưa xác minh khả năng đáp ứng |
| **Thống kê** | Chưa xác minh độ đầy đủ và nhất quán |
| **Lưu trữ/hiển thị** | Bản nghiên cứu ban đầu ghi nhận giới hạn non-commercial; cần đọc điều khoản hiện hành |
| **Định dạng** | API có thể tích hợp qua HTTP |

**Điểm mạnh:** Phạm vi thể thao rộng, có thể hữu ích cho dữ liệu tham khảo hoặc thông tin cơ bản.

**Điểm yếu/rủi ro:**
- Chưa có kiểm thử trực tiếp trong đợt cập nhật này.
- Chưa có bằng chứng đủ mạnh về độ đầy đủ và nhất quán của events, lineups và thống kê để làm đầu vào cho AI.
- Quyền sử dụng dữ liệu cần được xác minh.

**Đánh giá:** Chưa phù hợp để ưu tiên cho MVP. Không nên dùng làm nguồn dữ liệu phân tích chính khi chưa kiểm thử coverage và điều khoản.

---

### 3.5. Sportmonks

**Tổng quan:** Nhà cung cấp dữ liệu bóng đá thương mại, có nhiều nhóm dữ liệu chuyên sâu theo gói.

| Tiêu chí | Kết quả nghiên cứu hiện tại |
|---|---|
| **Gói miễn phí** | Bản nghiên cứu ban đầu ghi nhận phạm vi miễn phí rất giới hạn |
| **Giải đấu miễn phí** | Bản nghiên cứu ban đầu ghi nhận Danish Superliga và Scottish Premiership; cần xác minh lại |
| **Dữ liệu** | Nhiều loại dữ liệu chuyên sâu ở các gói trả phí |
| **Giá** | Giá gói cần kiểm tra trực tiếp tại thời điểm lựa chọn |

**Điểm mạnh:** Có thể là lựa chọn thương mại nếu sau này dự án cần coverage và dữ liệu chuyên sâu hơn.

**Điểm yếu/rủi ro:**
- Phạm vi miễn phí được ghi nhận ban đầu không phù hợp với giải đấu ưu tiên của MVP.
- Chưa kiểm thử trực tiếp và chưa xác minh giá/điều khoản hiện hành trong đợt cập nhật này.

**Đánh giá:** Tạm thời không ưu tiên cho MVP có ngân sách API bằng 0. Có thể đánh giá lại khi dự án có ngân sách.

---

## 4. Bảng so sánh tổng hợp

Ký hiệu:
- **Đã test:** endpoint đã được gọi trực tiếp và trả dữ liệu thành công.
- **Theo docs:** được mô tả trong tài liệu nhà cung cấp, chưa kiểm thử trực tiếp.
- **Chưa xác minh:** chưa đủ bằng chứng để kết luận.
- **Rủi ro:** có vấn đề cần giải quyết trước khi dùng cho sản phẩm công khai.

| Tiêu chí | football-data.org | API-Football Free | PitchAPI Free |
|---|---|---|---|
| **C1: Fixtures/kết quả** | Có theo coverage; chưa test | Có theo docs; chưa test | **Đã test** danh sách trận đã đấu; upcoming theo docs |
| **C2: Events** | Gói miễn phí cần xác minh | Có theo docs; chưa test | **Đã test** |
| **C3: Lineups** | Gói miễn phí cần xác minh | Có theo docs; chưa test | **Đã test** |
| **C4: Gói miễn phí** | Có | Có | Có |
| **C5: Request limit** | 10 req/phút theo nghiên cứu cũ; cần xác minh | 100 req/ngày theo pricing | Docs mô tả unlimited, có fair-use/burst guard |
| **C6: Quyền hiển thị công khai** | Chưa xác minh | **Rủi ro cao:** ToS không cấp sẵn quyền xuất bản dữ liệu | Chưa xác minh |
| **C7: Giải đấu** | Một số giải lớn theo coverage | Nhiều giải, coverage theo mùa | 77 giải theo docs |
| **C8: REST JSON/Java** | Có thể tích hợp | Có thể tích hợp | Có thể tích hợp |
| **C9: Thống kê đội** | Gói miễn phí cần xác minh | Có theo docs/coverage | Có theo docs; chưa test |
| **C10: Thống kê cầu thủ** | Gói miễn phí cần xác minh | Có theo docs/coverage | Có theo docs; chưa test |
| **Kiểm thử Postman trong dự án** | Chưa | Chưa | **Có: 5 nhóm endpoint thành công** |

**Kết luận từ bảng:** PitchAPI hiện có lợi thế về bằng chứng kiểm thử thực tế trong dự án. API-Football có hệ sinh thái endpoint phong phú nhưng vướng giới hạn quota và đặc biệt là quyền xuất bản dữ liệu. Chưa có cơ sở để chốt nhà cung cấp cuối cùng khi điều khoản của PitchAPI và các nguồn còn lại chưa được xác minh.

---

## 5. Phân tích tác động lên MVP

### 5.1. Nhu cầu dữ liệu thực tế theo Product Scope

MVP không yêu cầu phải có toàn bộ dữ liệu phân tích nâng cao.

**F02 – Fixtures và kết quả:**
- Cần danh sách trận của một giải đấu.
- Cần ngày/giờ, hai đội, trạng thái và tỷ số.
- Không yêu cầu live score nếu phạm vi MVP không có tính năng theo dõi trực tiếp.

**F03 – Match detail:**
- Cần thông tin trận, hai đội, giải đấu, thời gian, trạng thái và tỷ số.
- Events và lineups là dữ liệu bổ sung, không nên biến thành điều kiện bắt buộc nếu Product Scope không yêu cầu.

**F04 – Đồng bộ API vào database:**
- Dữ liệu cần được đồng bộ về database.
- Không gọi API trực tiếp mỗi khi người dùng mở trang.
- Cần cache và kiểm soát tần suất đồng bộ.

**F05 – Freshness/API error handling:**
- Cần lưu thời điểm đồng bộ gần nhất.
- Cần xử lý timeout, rate limit, lỗi nhà cung cấp và dữ liệu thiếu.
- Không được biến trường null hoặc trường không có thành giá trị 0.

**F06 – AI post-match analysis:**
Dữ liệu đầu vào được Product Scope xác định:
- Hai đội.
- Tỷ số.
- Trạng thái trận đã kết thúc.
- Thời lượng trận đấu.

Dữ liệu bổ sung:
- Events: bàn thắng, thẻ phạt, thay người.
- Lineups.
- Thống kê đội.

Nếu chỉ có dữ liệu bắt buộc, AI chỉ được viết phân tích cơ bản từ tỷ số và thông tin trận. Nếu có events, lineups hoặc thống kê thì có thể mở rộng phân tích tương ứng. AI phải phân biệt sự kiện xác nhận, diễn giải dựa trên dữ liệu và điều không thể kết luận.

**Lưu ý:** Trong payload Match Detail PitchAPI đã kiểm thử, có ngày/giờ, trạng thái và tỷ số; chưa xác nhận được trường thời lượng trận đấu. Cần xác minh nguồn cung cấp thời lượng hoặc xác định cách xử lý hợp lệ trước khi hoàn thiện F06. Không được tự suy diễn thời lượng thực tế từ thời gian bắt đầu và kết thúc nếu nguồn không cung cấp dữ liệu kết thúc đáng tin cậy.

### 5.2. football-data.org

- **F02:** Có tiềm năng đáp ứng fixtures/kết quả, nhưng cần xác minh coverage và độ cập nhật.
- **F03:** Có thể đáp ứng thông tin cơ bản; events/lineups ở gói miễn phí chưa được xác minh lại.
- **F06:** Nếu không có events và dữ liệu bổ sung, AI vẫn có thể tạo phân tích cơ bản từ dữ liệu bắt buộc của Product Scope. Tuy nhiên, nội dung sẽ hạn chế hơn.
- **Đánh giá:** Chưa ưu tiên do thiếu bằng chứng về dữ liệu bổ sung và quyền hiển thị công khai.

### 5.3. API-Football Free

- **F02:** Có fixtures/kết quả theo docs và coverage.
- **F03:** Có endpoint match detail, events, lineups và statistics theo docs.
- **F04/F05:** Có thể đồng bộ theo lô và cache; phải kiểm soát quota.
- **F06:** Có khả năng cung cấp dữ liệu cần thiết, nhưng phải kiểm tra coverage từng giải đấu/mùa giải.
- **Vấn đề:** 100 req/ngày giới hạn khả năng mở rộng. Quan trọng hơn, ToS không cấp sẵn quyền xuất bản dữ liệu trên sản phẩm của người dùng.

**Không sử dụng ước tính cũ 4 request/trận như một hằng số.** Số request thực tế phụ thuộc endpoint, cách truy vấn theo nhiều fixture ID, tham số dữ liệu, lịch đồng bộ và chiến lược cache. Cần thiết kế thử nghiệm quota riêng nếu API-Football được xem xét tiếp.

### 5.4. PitchAPI Free

- **F02:** Có fixtures theo tài liệu. Đã kiểm thử thành công danh sách trận theo giải đấu với `status=all`; endpoint upcoming được mô tả trong docs nhưng chưa test trực tiếp.
- **F03:** Đã kiểm thử thành công Match Detail, Events và Lineups cho một trận mẫu.
- **F04/F05:** Có thể tích hợp REST JSON và lưu dữ liệu vào database; cần xử lý HTTP 429, `Retry-After`, dữ liệu thiếu và các trường null.
- **F06:** Events và lineups đã được kiểm thử. Stats/advanced analytics chưa kiểm thử. Thời lượng trận đấu chưa xác nhận trong payload đã xem.
- **Vấn đề:** Quyền lưu trữ, hiển thị công khai, thương mại và tạo AI analysis chưa được xác minh.

**Đánh giá:** Có thể tiếp tục xem PitchAPI là ứng viên kỹ thuật ưu tiên cho prototype/MVP thử nghiệm nội bộ, nhưng chưa được coi là nguồn đã được duyệt cho sản phẩm công khai.

---

## 6. Phương án kiến trúc dữ liệu đề xuất

### Phương án A: PitchAPI một mình

- Dùng PitchAPI cho fixtures, kết quả, match detail, events và lineups.
- Lưu dữ liệu cần thiết vào database.
- Đồng bộ theo lịch hoặc tác vụ quản trị, không gọi API mỗi lần người dùng xem trang.
- Xử lý rate limit/fair-use và trường dữ liệu không có.
- Chỉ sử dụng sau khi quyền dữ liệu được xác minh.

**Ưu điểm:**
- Đã kiểm thử thành công năm nhóm endpoint quan trọng.
- Một nguồn dữ liệu giúp giảm độ phức tạp mapping.
- REST JSON dễ tích hợp với Spring Boot.

**Nhược điểm:**
- Chưa xác minh quyền sử dụng dữ liệu.
- Chưa test upcoming fixtures, stats và advanced analytics.
- Chưa xác nhận dữ liệu thời lượng trận đấu.

### Phương án B: football-data.org + PitchAPI

- football-data.org cung cấp fixtures/kết quả.
- PitchAPI cung cấp events, lineups và dữ liệu bổ sung sau trận.
- Cần mapping trận đấu giữa hai nhà cung cấp.

**Ưu điểm:**
- Có thể tận dụng coverage fixtures của một nguồn và dữ liệu chi tiết của nguồn còn lại.

**Nhược điểm:**
- Tăng độ phức tạp đồng bộ và mapping ID.
- Có rủi ro hai nguồn khác nhau về thời gian, tỷ số hoặc cách biểu diễn sự kiện.
- Quyền sử dụng phải được xác minh riêng cho cả hai nguồn.

### Phương án C: API-Football một mình

- Dùng API-Football cho fixtures, kết quả, events, lineups và statistics.
- Cache vào database, truy vấn theo lô và theo dõi quota.

**Ưu điểm:**
- Một nguồn dữ liệu, bộ endpoint phong phú.
- Có thể đáp ứng phần lớn nhu cầu kỹ thuật nếu coverage phù hợp.

**Nhược điểm:**
- 100 req/ngày ở gói Free.
- Coverage phụ thuộc giải đấu/mùa giải.
- Vướng vấn đề quyền xuất bản dữ liệu theo ToS.

### Phương án D: API-Football + PitchAPI

- API-Football làm nguồn fixtures/kết quả.
- PitchAPI bổ sung dữ liệu phân tích sau trận.

**Ưu điểm:**
- Có thể kết hợp dữ liệu từ hai nguồn.

**Nhược điểm:**
- Tốn công mapping và đối soát.
- Tăng số lượng tích hợp, lỗi đồng bộ và điểm phụ thuộc.
- Không giải quyết được vấn đề quyền sử dụng dữ liệu của từng nhà cung cấp.

### Đề xuất kiến trúc hiện tại

**Chưa chốt phương án production.**

Trong giai đoạn prototype kỹ thuật, PitchAPI là ứng viên ưu tiên để tiếp tục xây dựng adapter thử nghiệm vì đã có kết quả Postman thực tế. Tuy nhiên, cần tách lớp tích hợp API khỏi business logic để có thể thay thế nhà cung cấp sau này.

Đề xuất nguyên tắc thiết kế:
- Tạo lớp adapter/service riêng cho từng provider.
- Chuẩn hóa dữ liệu về các entity/domain model nội bộ như League, Team, Match, MatchEvent và Lineup.
- Không để DTO của nhà cung cấp lan trực tiếp vào controller hoặc frontend.
- Lưu provider ID riêng để mapping và truy vết nguồn.
- Ghi `lastSyncedAt`, trạng thái đồng bộ và lỗi đồng bộ.
- Cho phép dữ liệu tùy chọn bị thiếu mà không làm hỏng trang match detail hoặc quy trình AI.
- Chỉ gọi AI từ dữ liệu đã được lưu và kiểm tra ở backend.

---

## 7. Những câu hỏi cần xác minh trước khi chốt

| # | Câu hỏi | Cách xác minh | Mức độ quan trọng |
|---|---|---|---|
| Q1 | PitchAPI có cho phép hiển thị dữ liệu trên website/app công khai không? | Yêu cầu nhà cung cấp xác nhận bằng văn bản | **Bắt buộc** |
| Q2 | PitchAPI có cho phép lưu trữ/cache dữ liệu không? Thời hạn lưu trữ là bao lâu? | Yêu cầu xác nhận bằng văn bản | **Bắt buộc** |
| Q3 | PitchAPI có cho phép sử dụng dữ liệu làm đầu vào tạo AI analysis và công khai nội dung phân tích phát sinh không? | Yêu cầu xác nhận bằng văn bản | **Bắt buộc** |
| Q4 | Có yêu cầu attribution/credit không? Có quy định riêng với logo, ảnh đội và ảnh cầu thủ không? | Kiểm tra terms và hỏi nhà cung cấp | **Bắt buộc** |
| Q5 | Quyền sử dụng có bao gồm dự án thương mại/monetization không? | Yêu cầu xác nhận bằng văn bản | **Bắt buộc trước khi thương mại hóa** |
| Q6 | Khi ngừng sử dụng dịch vụ, dữ liệu đã lưu phải xóa hay được giữ lại? | Kiểm tra điều khoản lưu trữ và chấm dứt dịch vụ | Quan trọng |
| Q7 | Endpoint upcoming fixtures trả dữ liệu đúng cho Premier League 2025/2026 và mùa hiện tại không? | Kiểm thử `status=upcoming` và đối chiếu lịch | Quan trọng |
| Q8 | PitchAPI cung cấp thời lượng trận đấu ở endpoint/field nào? | Kiểm tra docs hoặc hỏi nhà cung cấp; không suy diễn | **Bắt buộc cho F06** |
| Q9 | Stats/advanced analytics có sẵn ổn định cho các trận Premier League không? | Kiểm thử một số trận và ghi nhận trường hợp unavailable | Có thể trì hoãn |
| Q10 | Fair-use/burst limit của PitchAPI cụ thể là bao nhiêu? | Hỏi nhà cung cấp, kiểm tra response 429 và `Retry-After` | Quan trọng |
| Q11 | API-Football có thể cấp giấy phép/quyền xuất bản dữ liệu phù hợp không? | Trao đổi với nhà cung cấp và/hoặc chủ thể nắm quyền dữ liệu | **Bắt buộc nếu chọn API-Football** |
| Q12 | Coverage thực tế của giải đấu/mùa giải được chọn là gì? | Kiểm tra coverage endpoint và gọi thử dữ liệu | **Bắt buộc** |

**Các câu hỏi về quyền sử dụng cần làm rõ cụ thể:**
- Public display trên website/app.
- Lưu trữ dữ liệu trong database và cache.
- Attribution/credit bắt buộc.
- Sử dụng trong dự án phi thương mại và thương mại.
- Monetization, quảng cáo hoặc subscription.
- Sử dụng dữ liệu làm đầu vào cho AI và công khai phân tích được tạo ra.
- Quyền dùng ảnh, logo, huy hiệu đội và ảnh cầu thủ.
- Thời hạn lưu trữ, xóa dữ liệu và nghĩa vụ khi chấm dứt hợp đồng.
- Nguồn gốc dữ liệu và quyền cấp lại (sub-licensing) của nhà cung cấp.

---

## 8. Giải đấu đề xuất cho MVP

**Đề xuất kỹ thuật ban đầu: English Premier League (Premier League).**

Lý do:
- Có mức độ nhận diện cao với người hâm mộ bóng đá.
- Đã được dùng trong quá trình kiểm thử PitchAPI.
- League ID đã kiểm thử: `l_4WFCIZ`.
- Mùa giải mẫu đã truy vấn: `2025/2026`.

| Giải đấu | Lý do xem xét | Rủi ro/công việc còn lại |
|---|---|---|
| **Premier League** | Đã có dữ liệu mẫu PitchAPI trả về thành công; phù hợp làm giải đấu thử nghiệm | Cần kiểm thử upcoming fixtures, coverage các trận và xác minh quyền sử dụng |
| **UEFA Champions League** | Giải đấu quốc tế có mức độ quan tâm cao | Chưa kiểm thử coverage thực tế với PitchAPI |
| **La Liga** | Có lượng người hâm mộ đáng kể | Chưa kiểm thử coverage và độ đầy đủ dữ liệu |

**Quyết định:** Chọn Premier League làm giải đấu thử nghiệm kỹ thuật trước. Chưa tuyên bố đây là giải đấu production chính thức cho đến khi hoàn thành xác minh quyền dữ liệu và coverage.

---

## 9. Kết luận và khuyến nghị

| Mục | Kết luận hiện tại |
|---|---|
| **Ứng viên có bằng chứng kỹ thuật tốt nhất** | **PitchAPI**, vì đã kiểm thử thành công leagues, matches, match detail, events và lineups |
| **Ứng viên có bộ endpoint phong phú** | API-Football, nhưng có quota 100 req/ngày ở Free và rủi ro quyền xuất bản dữ liệu |
| **Rủi ro lớn nhất** | Chưa xác minh quyền hiển thị công khai, lưu trữ và sử dụng dữ liệu cho AI analysis của PitchAPI |
| **Rủi ro kỹ thuật còn lại của PitchAPI** | Upcoming fixtures, stats/advanced analytics, live update, thời lượng trận đấu và fair-use limit chưa được kiểm thử/xác minh đầy đủ |
| **football-data.org** | Có thể đáp ứng lịch/kết quả cơ bản; dữ liệu bổ sung và quyền sử dụng cần xác minh |
| **TheSportsDB** | Chưa có đủ bằng chứng kiểm thử để ưu tiên |
| **Sportmonks** | Tạm không ưu tiên do phạm vi gói miễn phí được ghi nhận ban đầu hạn chế |
| **Giải đấu thử nghiệm** | Premier League |
| **Quyết định API production** | **Chưa chốt** |
| **Điều kiện để chốt** | Xác minh quyền dữ liệu bằng văn bản, kiểm tra coverage và hoàn tất các điểm kỹ thuật bắt buộc |

**Khuyến nghị:** Tiếp tục dùng PitchAPI làm ứng viên kỹ thuật chính trong giai đoạn prototype, nhưng giữ kiến trúc provider-independent. Không đưa dữ liệu lên sản phẩm công khai trước khi có xác nhận quyền sử dụng phù hợp. Không chọn API-Football làm phương án mặc định chỉ vì số lượng endpoint nhiều hơn.

---

## 10. Bước tiếp theo

Thứ tự công việc đề xuất:

1. **Xác minh licensing của PitchAPI:** gửi câu hỏi bằng văn bản về public display, storage/cache, attribution, commercial use, AI-derived analysis, images/logos và data retention.
2. **Xác minh các điểm kỹ thuật bắt buộc của PitchAPI:** upcoming fixtures, thời lượng trận đấu và fair-use limit. Chỉ cần kiểm tra các điểm còn thiếu, không cần tiếp tục gọi hàng loạt endpoint đã xác nhận.
3. **Kiểm tra coverage Premier League:** xác nhận dữ liệu có sẵn trên tập trận đại diện, không chỉ một trận mẫu.
4. **Đánh giá kết quả và chốt provider:** nếu quyền sử dụng không phù hợp, quay lại so sánh nhà cung cấp khác hoặc tìm nguồn dữ liệu có license phù hợp.
5. **Sau khi chốt provider:** thiết kế Data Mapping và API Integration Architecture cho Spring Boot.
6. **Tiếp theo:** nghiên cứu AI API theo yêu cầu F06.

---

## Lịch sử phiên bản

| Version | Ngày | Nội dung |
|---|---|---|
| 1.0 | 2026-11-02 | Bản nghiên cứu ban đầu |
| 1.2 | 2026-11-02 | Sửa nhận định PitchAPI không có fixtures; cập nhật 77 leagues theo docs; bổ sung kết quả Postman thực tế cho 5 nhóm endpoint; phân biệt dữ liệu đã test và chưa test; cập nhật đánh giá API-Football và rủi ro licensing; chưa chốt provider production |
