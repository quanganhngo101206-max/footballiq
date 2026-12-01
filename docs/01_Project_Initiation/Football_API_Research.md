# FOOTBALL API RESEARCH
## FOOTBALL IQ – Technical Research

**Document Version:** 1.0
**Document Status:** Draft – Awaiting Review
**Ngày nghiên cứu:** 2026-11-02
**Tài liệu liên quan:** Product Scope v1.0

---

## 1. Tiêu chí đánh giá

Trước khi so sánh, xác định những gì dự án thực sự cần từ một Football API theo thứ tự ưu tiên:

| # | Tiêu chí | Lý do |
|---|---|---|
| C1 | **Dữ liệu bắt buộc có sẵn** | Fixtures, kết quả, trạng thái trận đấu → F02, F03 | 
| C2 | **Sự kiện trận đấu** | Bàn thắng, thẻ phạt, thay người → dữ liệu bổ sung cho F06 |
| C3 | **Đội hình (lineups)** | Đội hình xuất phát, đội hình dự bị → dữ liệu tùy chọn cho F03, F06 |
| C4 | **Gói miễn phí tồn tại và dùng được** | Ngân sách 0 đồng |
| C5 | **Giới hạn request đủ dùng** | Phải đủ cho vận hành sản phẩm thật (không chỉ phát triển) |
| C6 | **Cho phép lưu trữ và hiển thị công khai** | Điều kiện bắt buộc của sản phẩm thật |
| C7 | **Giải đấu lớn có sẵn ở gói miễn phí** | Ít nhất 1 giải đấu có đủ người quan tâm |
| C8 | **Tài liệu rõ ràng, dễ tích hợp với Java** | REST JSON là yêu cầu tối thiểu |
| C9 | **Thống kê đội (possession, shots, v.v.)** | Dữ liệu tùy chọn, tăng chất lượng phân tích AI |
| C10 | **Thống kê cầu thủ** | Không cần trong MVP (Version 2) |

---

## 2. Ứng viên được xem xét

Dựa trên nghiên cứu tháng 5–11/2026, có 5 ứng viên thực sự có gói miễn phí dùng được:

1. **football-data.org**
2. **API-Football (api-sports.io)**
3. **PitchAPI**
4. **TheSportsDB**
5. **Sportmonks** (có gói miễn phí nhưng rất giới hạn)

Đã loại: TheStatsAPI (chỉ có trial 7 ngày, sau đó $50/tháng), Sportradar (enterprise), SportsDataIO (free trial Champions League only).

---

## 3. Phân tích từng ứng viên

### 3.1. football-data.org

**Tổng quan:** API bóng đá miễn phí lâu đời nhất (từ 2013), do cá nhân Daniel Freitag vận hành. Người sáng lập cam kết giữ các giải đấu miễn phí mãi mãi.

| Tiêu chí | Chi tiết |
|---|---|
| **Gói miễn phí** | Có, vĩnh viễn |
| **Giới hạn request** | 10 req/phút |
| **Số giải đấu miễn phí** | 12 giải đấu lớn |
| **Giải đấu miễn phí** | FIFA World Cup (WC), UEFA Champions League (CL), Premier League (PL), Bundesliga (BL1), La Liga (PD), Serie A (SA), Ligue 1 (FL1), Eredivisie (DED), Primeira Liga (PPL), Championship (ELC), Campeonato Brasileiro Série A (BSA), và một số giải khác |
| **Fixtures/kết quả** | Có, nhưng **có độ trễ** trên gói miễn phí |
| **Trạng thái trận** | Có |
| **Sự kiện trận (goals, cards, subs)** | **Không có trên gói miễn phí.** Cần gói trả phí |
| **Đội hình (lineups)** | **Không có trên gói miễn phí.** Cần gói trả phí |
| **Thống kê đội** | Không có trên gói miễn phí |
| **Thống kê cầu thủ** | Không có trên gói miễn phí |
| **Live scores** | **Không.** Cần gói trả phí (€12/tháng) |
| **Lưu trữ dữ liệu** | Cho phép |
| **Hiển thị công khai / thương mại** | **Cần xác minh điều khoản.** Nhiều nguồn mô tả là "học tập, hobby, personal project". Chưa rõ có cho phép sản phẩm thật hiển thị công khai không |
| **Giá trả phí** | €12/tháng (livescores) – €199/tháng |
| **Định dạng** | REST JSON |
| **Tài liệu** | Rõ ràng, developer-friendly |

**Điểm mạnh:** Miễn phí vĩnh viễn, các giải đấu lớn nhất châu Âu, tài liệu tốt, cộng đồng lớn.

**Điểm yếu quan trọng:** Không có sự kiện trận đấu và đội hình ở gói miễn phí. Đây là thiếu sót nghiêm trọng đối với FOOTBALL IQ vì phân tích AI sau trận cần ít nhất sự kiện bàn thắng để có nội dung. Độ trễ dữ liệu cũng cần xác minh chính xác.

---

### 3.2. API-Football (api-sports.io)

**Tổng quan:** Một trong những API bóng đá phổ biến nhất, có mặt trên RapidAPI. Phủ hơn 1,200 giải đấu, cung cấp live data với cập nhật mỗi 15 giây.

| Tiêu chí | Chi tiết |
|---|---|
| **Gói miễn phí** | Có, không hết hạn |
| **Giới hạn request** | 100 req/ngày, 10 req/phút |
| **Số giải đấu miễn phí** | Tất cả giải đấu được liệt kê, nhưng một số mùa giải bị giới hạn |
| **Fixtures/kết quả** | Có |
| **Trạng thái trận** | Có, live với cập nhật 15 giây |
| **Sự kiện trận (goals, cards, subs, VAR)** | **Có** (`GET /fixtures/events`) |
| **Đội hình (lineups)** | **Có** (`GET /fixtures/lineups`) |
| **Thống kê đội** | **Có** (`GET /fixtures/statistics`) – possession, shots, corners, v.v. |
| **Thống kê cầu thủ** | **Có** (`GET /fixtures/players`) |
| **Live scores** | Có |
| **Lưu trữ dữ liệu** | Cho phép cache |
| **Hiển thị công khai / thương mại** | **Cần đọc kỹ ToS.** Gói miễn phí thường dành cho development/prototyping. Cần xác minh quyền hiển thị công khai |
| **Giá trả phí** | $19/tháng (7,500 req/ngày) – $39/tháng |
| **Định dạng** | REST JSON |
| **Tài liệu** | Đầy đủ, có docs riêng cho từng endpoint |

**Điểm mạnh:** Cung cấp đầy đủ dữ liệu bắt buộc, bổ sung và tùy chọn ngay cả ở gói miễn phí. Live data, sự kiện, lineups, thống kê đội, thống kê cầu thủ đều có.

**Điểm yếu quan trọng:** 100 req/ngày là giới hạn rất thấp cho sản phẩm thật. Với chiến lược cache tốt (không gọi API mỗi lần xem), con số này có thể đủ để **phát triển và kiểm thử**. Tuy nhiên, khi có người dùng thật, 100 req/ngày có thể hết rất nhanh ngay cả khi cache tốt (ví dụ: 10 trận một ngày, mỗi trận cần 3–4 loại endpoint = 30–40 req để sync ban đầu). Cần tính toán kỹ.

**Rủi ro quyền sử dụng:** Cần xác minh điều khoản gói miễn phí cho phép sản phẩm công khai không.

---

### 3.3. PitchAPI

**Tổng quan:** API miễn phí hoàn toàn, chuyên về dữ liệu phân tích sau trận. Cung cấp 88 advanced metrics, xG, heatmaps, pass networks, shot coordinates.

| Tiêu chí | Chi tiết |
|---|---|
| **Gói miễn phí** | Có, hoàn toàn miễn phí, chỉ có một gói duy nhất |
| **Giới hạn request** | Chưa xác định rõ, cần kiểm tra |
| **Số giải đấu** | 42 giải đấu |
| **Lịch thi đấu / fixtures** | **Không.** Chỉ trả về trận đã diễn ra theo mặc định |
| **Kết quả** | Có (post-match) |
| **Trạng thái trận** | Không có live status |
| **Sự kiện trận** | Có (bàn thắng, thẻ, thay người) |
| **Đội hình (lineups)** | Có, bao gồm predicted và confirmed lineups |
| **Thống kê đội** | Có và rất chi tiết (xG, possession, shots, pass networks) |
| **Thống kê cầu thủ** | Có và rất chi tiết (per-player stats, heatmaps) |
| **Live scores** | **Không.** Post-match only. |
| **Lịch sử** | Có đến 2021 |
| **Lưu trữ / hiển thị** | **Cần đọc ToS.** SDK MIT license, nhưng quyền dữ liệu tách biệt |
| **Giá** | Miễn phí |
| **Định dạng** | REST JSON, có Python SDK |

**Điểm mạnh:** Miễn phí hoàn toàn, dữ liệu phân tích sâu nhất trong danh sách, không có giới hạn request rõ ràng.

**Điểm yếu quan trọng:** **Không có lịch thi đấu (fixtures).** Không có live status. Chỉ trả về trận đã diễn ra. Điều này có nghĩa là PitchAPI không thể một mình đáp ứng F02 (xem lịch thi đấu và kết quả). Chỉ dùng được cho phần phân tích sau trận (F06).

---

### 3.4. TheSportsDB

**Tổng quan:** Dữ liệu do cộng đồng đóng góp, 617 giải đấu bóng đá, nhiều môn thể thao khác.

| Tiêu chí | Chi tiết |
|---|---|
| **Gói miễn phí** | Có (dùng test API key) |
| **Giới hạn request** | 30 req/phút |
| **Số giải đấu** | 617 bóng đá |
| **Fixtures/kết quả** | Có |
| **Sự kiện trận** | Hạn chế |
| **Đội hình** | Không có đáng kể |
| **Thống kê** | Rất hạn chế, dữ liệu do cộng đồng đóng góp nên thiếu nhất quán |
| **Lưu trữ / hiển thị** | **Chỉ non-commercial** trên gói miễn phí |
| **Giá** | $9/tháng Patreon cho premium |

**Kết luận:** Không phù hợp. Dữ liệu thiếu nhất quán, không thể dùng cho AI phân tích, gói miễn phí chỉ cho non-commercial.

---

### 3.5. Sportmonks

| Tiêu chí | Chi tiết |
|---|---|
| **Gói miễn phí** | Chỉ có Danish Superliga và Scottish Premiership |
| **Dữ liệu** | Rất chi tiết ở gói trả phí |
| **Giá trả phí** | €29/tháng (Starter) trở lên |

**Kết luận:** Gói miễn phí không có giải đấu nào có giá trị với người dùng Việt Nam. Loại khỏi xem xét.

---

## 4. Bảng so sánh tổng hợp

| Tiêu chí | football-data.org (Free) | API-Football (Free) | PitchAPI (Free) |
|---|---|---|---|
| **C1: Fixtures/kết quả** | Có (có độ trễ) | Có (live) | Không (post-match only) |
| **C2: Sự kiện trận** | ❌ Không | ✅ Có | ✅ Có |
| **C3: Lineups** | ❌ Không | ✅ Có | ✅ Có |
| **C4: Gói miễn phí** | ✅ Vĩnh viễn | ✅ Không hết hạn | ✅ Hoàn toàn miễn phí |
| **C5: Giới hạn request** | 10 req/phút | ⚠️ 100 req/ngày | Chưa rõ |
| **C6: Quyền hiển thị công khai** | ⚠️ Cần xác minh | ⚠️ Cần xác minh | ⚠️ Cần xác minh |
| **C7: Giải đấu lớn** | ✅ Top 5 châu Âu + UCL | ✅ 1,200+ giải | ✅ 42 giải |
| **C8: Tài liệu/REST JSON** | ✅ Rất tốt | ✅ Tốt | ✅ Có Python SDK |
| **C9: Thống kê đội** | ❌ Không | ✅ Có | ✅ Có (rất chi tiết) |
| **C10: Thống kê cầu thủ** | ❌ Không | ✅ Có | ✅ Có (rất chi tiết) |

---

## 5. Phân tích tác động lên MVP

### football-data.org (Free)
- **F02 (lịch thi đấu):** Có thể dùng được, nhưng scores có độ trễ → không hiển thị live được. Ổn với phân tích sau trận.
- **F03 (chi tiết trận):** Thiếu lineups và sự kiện → chỉ hiển thị tỷ số và hai đội. Rất thiếu so với kỳ vọng.
- **F06 (AI phân tích):** **Dữ liệu đầu vào rất nghèo.** Chỉ có tỷ số và hai đội. AI chỉ có thể viết "Đội A thắng Đội B 2-1" mà không có sự kiện nào để phân tích. Phân tích sau trận sẽ rất nghèo nàn, không đủ để tạo giá trị.
- **Đánh giá:** Không đủ cho phân tích AI ở mức có giá trị. Chỉ phù hợp nếu mục tiêu là "xem lịch thi đấu" thuần túy.

### API-Football (Free)
- **F02:** Đầy đủ, có live.
- **F03:** Đầy đủ, có lineups, sự kiện, thống kê.
- **F06:** Dữ liệu đầu vào tốt, đáp ứng cả dữ liệu bắt buộc, bổ sung và tùy chọn.
- **Vấn đề:** 100 req/ngày. Cần tính toán khả năng đủ dùng.

**Ước tính request mỗi ngày (1 giải đấu, ngày bình thường):**
- Sync lịch thi đấu: 1 req/ngày
- Kết quả cuối ngày: 1 req/ngày
- Mỗi trận (sau khi kết thúc): fixtures detail (1) + events (1) + lineups (1) + statistics (1) = 4 req/trận
- Ngày bình thường ~3 trận: 3 × 4 = 12 req
- Tổng ngày bình thường: ~14 req → **Đủ**

**Ngày thi đấu dày (cuối tuần, ~8 trận):**
- 8 × 4 = 32 req + 2 = 34 req → **Đủ**

**Kết luận:** 100 req/ngày đủ nếu cache tốt và chỉ sync khi trận kết thúc. **Không đủ** nếu cần live updates liên tục hoặc nhiều giải đấu cùng lúc. Phù hợp MVP với 1 giải đấu.

### PitchAPI (Free)
- **F02:** **Không thể dùng.** Không có fixtures.
- **F03:** Có sau trận, không có live.
- **F06:** Rất phong phú dữ liệu phân tích.
- **Kết luận:** Không thể dùng độc lập. Chỉ dùng được để **bổ sung** dữ liệu phân tích cho F06 sau trận.

---

## 6. Phương án kiến trúc dữ liệu đề xuất

### Phương án A: API-Football (Free) một mình
- Dùng API-Football cho toàn bộ: fixtures, kết quả, sự kiện, lineups, thống kê.
- Cache tất cả vào database.
- Chỉ gọi API khi cần sync dữ liệu mới.
- **Ưu:** Đơn giản, một nguồn duy nhất.
- **Nhược:** Giới hạn 100 req/ngày, cần cache rất kỹ. Quyền sử dụng cần xác minh.

### Phương án B: football-data.org + PitchAPI
- football-data.org: fixtures và kết quả (lịch thi đấu).
- PitchAPI: sự kiện, lineups, thống kê sâu sau trận.
- **Ưu:** Kết hợp điểm mạnh, không bị giới hạn 100 req/ngày.
- **Nhược:** Phức tạp hơn, cần mapping dữ liệu giữa hai nguồn (ID trận đấu khác nhau). Rủi ro không khớp dữ liệu.

### Phương án C: API-Football (Free) + PitchAPI bổ sung
- API-Football: fixtures, kết quả, sự kiện, lineups cơ bản.
- PitchAPI: bổ sung dữ liệu phân tích sâu (xG, heatmaps) nếu cần.
- **Ưu:** Linh hoạt, tận dụng điểm mạnh của cả hai.
- **Nhược:** Phức tạp hơn Phương án A.

**Đề xuất cho MVP: Phương án A (API-Football một mình)**

Lý do: MVP dùng catalog provider nhưng chỉ đồng bộ các mùa do Admin chọn, nhằm kiểm soát fair-use và không đồng bộ hàng loạt. Coverage và quyền sử dụng phải xác minh theo từng mùa; không cam kết bao phủ toàn cầu.

---

## 7. Những câu hỏi cần xác minh trước khi chốt

Đây là những điểm **chưa thể kết luận chỉ từ nghiên cứu tài liệu**, phải kiểm tra trực tiếp:

| # | Câu hỏi | Cách xác minh | Mức độ quan trọng |
|---|---|---|---|
| Q1 | API-Football free tier có cho phép hiển thị dữ liệu trên sản phẩm công khai không? | Đọc ToS tại api-football.com, nếu chưa rõ thì email support | **Bắt buộc** |
| Q2 | API-Football free tier có giới hạn mùa giải nào? Dữ liệu mùa giải hiện tại (2025–2026) có đầy đủ không? | Đăng ký key miễn phí, gọi thử endpoint `/leagues` và `/fixtures` | **Bắt buộc** |
| Q3 | Sự kiện trận đấu (goals, cards, subs) có đầy đủ ở gói miễn phí cho các giải lớn (Premier League, La Liga, v.v.) không? | Gọi thử `GET /fixtures/events?fixture={id}` với một trận đã kết thúc | **Bắt buộc** |
| Q4 | Lineups có đầy đủ không, hay chỉ có ở một số giải? | Gọi thử `GET /fixtures/lineups?fixture={id}` | **Quan trọng** |
| Q5 | PitchAPI có giới hạn request không? Điều khoản cho phép sản phẩm công khai không? | Đọc ToS tại pitchapi.dev, thử đăng ký | **Quan trọng** |
| Q6 | football-data.org lineups/events có phải trả phí thêm hay chỉ cần nâng tier? | Đọc trang coverage tại football-data.org/coverage | Tham khảo |

---

## 8. Giải đấu đề xuất cho MVP

Chưa chốt chính thức, nhưng có thể đề xuất dựa trên nghiên cứu:

| Giải đấu | Lý do phù hợp | Rủi ro |
|---|---|---|
| **Premier League** | Được quan tâm nhất toàn cầu, dữ liệu đầy đủ nhất ở cả hai API | API-Football free tier cần xác minh mùa giải hiện tại |
| **UEFA Champions League** | Có ở cả football-data.org lẫn API-Football miễn phí, nhiều người quan tâm | Thi đấu không đều (chỉ theo lịch Champions League) |
| **La Liga** | Người hâm mộ Việt Nam quan tâm nhiều | Dữ liệu sự kiện cần kiểm tra |

**Đề xuất kiểm thử:** Đăng ký API-Football free key, gọi thử dữ liệu Premier League mùa 2025–2026 trước khi chốt.

---

## 9. Kết luận và khuyến nghị

| Mục | Kết luận |
|---|---|
| Ứng viên tốt nhất cho MVP | **API-Football (Free)** – cung cấp đầy đủ dữ liệu bắt buộc, bổ sung và tùy chọn ngay cả ở gói miễn phí |
| Rủi ro lớn nhất | Quyền hiển thị công khai của gói miễn phí chưa xác minh |
| Rủi ro thứ hai | 100 req/ngày đủ cho 1 giải đấu với cache tốt, nhưng không có nhiều dư địa |
| football-data.org | Không đủ cho phân tích AI sau trận vì thiếu sự kiện và lineups ở gói miễn phí |
| PitchAPI | Không đủ một mình vì không có fixtures; tiềm năng bổ sung ở Version 2 |
| Bước tiếp theo bắt buộc | Xác minh Q1 (quyền sử dụng) và Q2–Q4 (dữ liệu thực tế) trước khi chọn API |
| Quyết định chính thức | Chưa chốt, chờ kết quả xác minh |

---

## 10. Bước tiếp theo

1. Đăng ký key API-Football miễn phí, gọi thử các endpoint Q2–Q4.
2. Đọc kỹ Terms of Service của API-Football và PitchAPI (Q1, Q5).
3. Dựa trên kết quả, chốt giải đấu đầu tiên và xác nhận Phương án A.
4. Song song: bắt đầu nghiên cứu AI API.