# FOOTBALL IQ – USE CASE SPECIFICATION SUMMARY

**Trạng thái:** UC01–UC08, UC10 và UC12 là các Use Case thuộc phạm vi hiện tại; UC09/F06 được DEFERRED khỏi MVP; UC11/F09b vẫn DEFERRED / OUT OF MVP.  
**Quy tắc dùng chung:** F05 – Data Freshness.  
**Giai đoạn hiện tại:** Đồng bộ Use Case với AI Analysis deferred, catalog nhiều giải/mùa theo provider coverage, Admin chọn phạm vi sync và UI responsive.

---

## 1. Danh sách tổng quan

| Mã UC | Tên Use Case | Actor chính | Requirement | Priority |
|---|---|---|---|---|
| UC01 | Đăng ký tài khoản | Guest | F01 | Must |
| UC02 | Đăng nhập | Guest | F01 | Must |
| UC03 | Đăng xuất | User, Admin | F01 | Must |
| UC04 | Xem trang chủ | Guest, User, Admin | F07 | Must |
| UC05 | Xem danh sách trận đấu | Guest, User, Admin | F02 | Must |
| UC06 | Xem chi tiết trận đấu | Guest, User, Admin | F03 | Must |
| UC07 | Đồng bộ dữ liệu từ Football API | Scheduler | F04 | Must |
| UC08 | Xem danh sách và hồ sơ đội bóng | Guest, User | F08 | Should |
| UC09 | Tạo và xem phân tích AI sau trận | Admin, Guest, User | F06 | Deferred |
| UC10 | Theo dõi và bỏ theo dõi đội bóng | User (bao gồm Admin) | F09a | Should |
| UC11 | Lọc trận đấu theo đội đang theo dõi | User (bao gồm Admin) | F09b | Should |
| UC12 | Trang quản trị tổng hợp | Admin | F10 | Must |

## 2. Tổng hợp từng Use Case

### UC01 – Đăng ký tài khoản

**Actor:** Guest

**Mục tiêu:** Tạo tài khoản mới để sử dụng các chức năng dành cho người dùng đã đăng nhập.

**Luồng chính:**
1. Guest truy cập trang đăng ký.
2. Hệ thống hiển thị biểu mẫu.
3. Guest nhập email và mật khẩu.
4. Hệ thống kiểm tra dữ liệu.
5. Hệ thống chuẩn hóa email.
6. Kiểm tra email đã tồn tại hay chưa.
7. Nếu hợp lệ, hệ thống băm mật khẩu và tạo tài khoản với role `USER`.
8. Thông báo đăng ký thành công.

**Ngoại lệ chính:**
- Email trống hoặc sai định dạng.
- Mật khẩu trống.
- Email đã tồn tại.
- Lỗi hệ thống hoặc database.

**Quy tắc đã chốt:**
- Email là định danh đăng nhập.
- Email không phân biệt chữ hoa/chữ thường.
- Trim khoảng trắng và chuyển email thành chữ thường trước khi kiểm tra trùng và lưu.
- Mật khẩu phải được băm, không lưu plaintext.
- Tài khoản đăng ký công khai mặc định có role `USER`.
- Không xác minh email và không có quên mật khẩu trong MVP.
- Guest không thể tự đăng ký tài khoản Admin.

### UC02 – Đăng nhập

**Actor:** Guest

**Mục tiêu:** Xác thực tài khoản và tạo phiên đăng nhập.

**Luồng chính:**
1. Guest truy cập trang đăng nhập.
2. Nhập email và mật khẩu.
3. Hệ thống kiểm tra dữ liệu.
4. Chuẩn hóa email bằng cách trim và chuyển thành chữ thường.
5. Tìm tài khoản theo email.
6. So sánh mật khẩu nhập vào với mật khẩu đã băm.
7. Kiểm tra tài khoản có được phép đăng nhập không.
8. Nếu hợp lệ, tạo session và chuyển đến trang phù hợp.

**Ngoại lệ chính:**
- Email trống hoặc không hợp lệ.
- Mật khẩu trống.
- Không tìm thấy tài khoản.
- Sai mật khẩu.
- Tài khoản bị vô hiệu hóa.
- Lỗi hệ thống/database.

**Quy tắc đã chốt:**
- Email được chuẩn hóa giống UC01.
- Không lưu mật khẩu dạng plaintext.
- Không tạo session khi xác thực thất bại.
- Tài khoản không tồn tại, sai mật khẩu hoặc bị vô hiệu hóa dùng cùng thông báo lỗi:

  `Thông tin đăng nhập không chính xác hoặc tài khoản không thể đăng nhập.`

- Mục đích là tránh tiết lộ tài khoản có tồn tại hay không.

### UC03 – Đăng xuất

**Actor:** User, Admin

**Mục tiêu:** Kết thúc phiên đăng nhập hiện tại.

**Luồng chính:**
1. User/Admin chọn đăng xuất.
2. Hệ thống tiếp nhận yêu cầu.
3. Xác định session hiện tại.
4. Vô hiệu hóa session.
5. Xóa thông tin xác thực phía trình duyệt theo cơ chế xác thực đang sử dụng.
6. Chuyển về trang chủ hoặc trang đăng nhập.
7. Thông báo kết quả.

**Ngoại lệ chính:**
- Session hết hạn.
- Session không hợp lệ.
- Có lỗi khi thực hiện đăng xuất.

**Quy tắc đã chốt:**
- Chỉ kết thúc session hiện tại.
- Không xóa tài khoản hoặc dữ liệu nghiệp vụ.
- Sau đăng xuất phải xác thực lại mới truy cập được chức năng bảo vệ.
- Backend phải từ chối session cũ đã bị vô hiệu hóa, kể cả khi trình duyệt không xóa được cookie/token.
- Không được thông báo đăng xuất thành công nếu session thực tế chưa bị vô hiệu hóa.

### UC04 – Xem trang chủ

**Actor:** Guest, User, Admin

**Mục tiêu:** Cung cấp cái nhìn nhanh về các trận đấu trong phạm vi dữ liệu MVP.

**Nội dung chính:**
- Danh sách trận đang diễn ra, sắp diễn ra và vừa kết thúc theo quy tắc ưu tiên.
- Các trận còn lại trong phạm vi dữ liệu đã đồng bộ.

**Luồng chính:**
1. Actor truy cập trang chủ.
2. Hệ thống truy vấn dữ liệu trận đấu đã lưu.
3. Hệ thống sắp xếp và phân nhóm theo trạng thái/thời gian.
4. Hiển thị danh sách trận.
5. Actor chọn trận để xem chi tiết nếu cần.

**Ngoại lệ chính:**
- Chưa có trận đấu trong database.
- Lỗi truy vấn dữ liệu trận đấu.

**Quy tắc đã chốt:**
- Trang chủ hiển thị trận thuộc giải/mùa đã chọn hoặc toàn bộ dữ liệu đã đồng bộ; không lọc theo đội đang theo dõi.
- Ưu tiên trận đang diễn ra, trận có kickoff trong 24 giờ tiếp theo và trận kết thúc trong 48 giờ gần nhất. Các trận còn lại vẫn hiển thị ở nhóm thông thường.
- Trong nhóm ưu tiên: trận đang diễn ra đứng trước; trận sắp diễn ra sắp xếp kickoff tăng dần; trận vừa kết thúc sắp xếp kickoff giảm dần. Nhóm thông thường sắp xếp kickoff giảm dần.
- Home không hiển thị AI Analysis và không phụ thuộc UC09/F06.
- Không có cá nhân hóa trong MVP.
- Không tự thêm tin tức, bảng xếp hạng, thống kê hoặc nội dung ngoài phạm vi.

### UC05 – Xem danh sách trận đấu

**Actor:** Guest, User, Admin

**Mục tiêu:** Xem lịch thi đấu và kết quả theo giải đấu và mùa giải.

**Quy tắc theo ERD Revision 4:**
- Mỗi Match thuộc đúng một CompetitionSeason.
- Catalog có thể chứa nhiều Competition và CompetitionSeason do provider cung cấp.
- Người dùng chọn Competition/season đã có dữ liệu; chỉ đọc database, không gọi API theo từng lượt xem.
- Admin bật các CompetitionSeason cần đồng bộ; coverage và quyền sử dụng phải được xác minh theo từng mục.
- Quốc gia ưu tiên của User chỉ dùng để sắp xếp/đề xuất giải đấu quốc nội phù hợp, không giới hạn quyền xem giải đấu khác.

**Luồng chính:**
1. Actor truy cập danh sách trận.
2. Actor chọn CompetitionSeason hoặc giữ bộ lọc tất cả giải đã đồng bộ.
3. Hệ thống truy vấn các trận đấu trong database theo lựa chọn và ngày nếu có.
4. Sắp xếp theo thời gian tăng dần.
5. Chuyển thời gian sang UTC+7.
6. Hiển thị thông tin trận đấu.

**Thông tin hiển thị:**
- Đội chủ nhà.
- Đội khách.
- Tên Competition.
- Nhãn CompetitionSeason.
- Thời gian.
- Trạng thái trận.
- Tỷ số nếu có.

**Ngoại lệ chính:**
- Không có trận đấu.
- Trận chưa có tỷ số.
- Trận bị hoãn hoặc hủy nếu API hỗ trợ.
- Lỗi truy vấn database.
- Dữ liệu chưa được đồng bộ mới nhất.

**Quy tắc đã chốt:**
- Danh sách hỗ trợ chọn Competition/season và lọc ngày; chỉ trận đã lưu trong database được hiển thị.
- Mỗi Match bắt buộc thuộc một CompetitionSeason.
- Database hỗ trợ nhiều giải đấu và mùa giải; quốc gia ưu tiên chỉ ảnh hưởng thứ tự đề xuất, không giới hạn quyền xem.
- Hiển thị cả trận sắp diễn ra và trận đã kết thúc.
- Sắp xếp thời gian tăng dần.
- Thời gian UTC+7.
- Backend ánh xạ trạng thái từ Football API và lưu vào database trong quá trình đồng bộ.
- Không tự ánh xạ lại trạng thái mỗi lần đọc.
- Bộ lọc ngày có sẵn; bộ lọc vòng đấu không thuộc MVP.
- Freshness và cảnh báo dữ liệu cũ thuộc F05.

### UC06 – Xem chi tiết trận đấu

**Actor:** Guest, User, Admin

**Mục tiêu:** Xem thông tin cơ bản của một trận đấu, bao gồm giải đấu và mùa giải mà trận thuộc về.

**Luồng chính:**
1. Actor chọn trận từ danh sách hoặc truy cập URL trực tiếp.
2. Hệ thống nhận match ID.
3. Truy vấn trận đấu trong database.
4. Chuẩn bị thông tin trận.
5. Hiển thị chi tiết.

**Thông tin hiển thị:**
- Hai đội tham gia.
- Tên Competition.
- Nhãn CompetitionSeason.
- Thời gian UTC+7.
- Trạng thái.
- Tỷ số nếu có.

**Ngoại lệ chính:**
- ID không hợp lệ.
- ID hợp lệ nhưng không tìm thấy trận.
- Trận chưa có tỷ số.
- Lỗi truy vấn database.

**Quy tắc đã chốt:**
- Match được xác định thuộc giải đấu/mùa giải thông qua CompetitionSeason.
- Chi tiết hiển thị Competition và season thực tế của Match.
- Dữ liệu lấy từ database, không gọi API mỗi lần xem.
- Không tự tạo hoặc suy đoán dữ liệu còn thiếu.
- Trạng thái được ánh xạ và lưu bởi UC07.
- Không bao gồm sự kiện, đội hình, thống kê, phân tích AI hoặc thảo luận trong UC06.
- Freshness thuộc F05.

### UC07 – Đồng bộ dữ liệu từ Football API

**Actor chính:** Admin, Scheduler  
**Actor phụ:** Football API

**Mục tiêu:** Lấy metadata catalog từ provider và đồng bộ các CompetitionSeason được Admin bật vào database.

**Luồng chính:**
1. Admin chủ động yêu cầu làm mới catalog; không gọi provider theo lượt xem trang.
2. Scheduler kiểm tra các CompetitionSeason đang bật và chỉ chạy mục đã đến hạn tối thiểu.
3. Hệ thống tạo SyncRun chỉ cho CompetitionSeason đó.
4. Gửi yêu cầu đến Football API, nhận dữ liệu, ánh xạ và lưu dữ liệu hợp lệ.
5. Ghi nhận nguồn, thời gian và trạng thái; tiếp tục theo lịch có kiểm soát với các mùa đang bật.
6. Hoàn tất lượt chạy.

**Ba trạng thái kết quả:**

| Trạng thái | Ý nghĩa |
|---|---|
| Thành công | Toàn bộ phạm vi đồng bộ được xử lý và lưu thành công |
| Thành công một phần | Một phần dữ liệu hợp lệ đã được lưu, phần còn lại chưa xử lý thành công |
| Thất bại | Không xác nhận được kết quả cập nhật hợp lệ |

**Ngoại lệ chính:**
- API không phản hồi hoặc lỗi.
- API trả về danh sách rỗng hợp lệ.
- Thiếu trường dữ liệu.
- Dữ liệu không hợp lệ hoặc không ánh xạ được.
- Database không lưu được.
- Một phần dữ liệu được lưu, phần còn lại thất bại.
- Cache refresh thất bại.
- API rate limit.

**Quy tắc quan trọng đã chốt:**
- Admin chọn CompetitionSeason cần đồng bộ; không tự bật toàn bộ catalog.
- Mỗi SyncRun theo giải đấu gắn với đúng một CompetitionSeason; `competition_season_id` chỉ NULL với tác vụ thực sự ở phạm vi toàn hệ thống.
- Không gộp nhiều CompetitionSeason vào một SyncRun.
- Tần suất đồng bộ phải tôn trọng fair-use/rate limit; mặc định tối thiểu 30 phút giữa hai lần chạy cùng season, có thể cấu hình cao hơn.
- Database là nguồn dữ liệu chính, cache chỉ hỗ trợ tăng tốc.
- API trả về danh sách rỗng hợp lệ vẫn được xem là đồng bộ thành công với 0 bản ghi.
- Không tự xóa dữ liệu cũ khi API trả danh sách rỗng.
- Cache lỗi không tự động làm thay đổi trạng thái đồng bộ dữ liệu nếu database đã lưu đầy đủ.
- Lỗi đồng bộ không được xóa dữ liệu cũ.
- Không gọi API trực tiếp mỗi lần người dùng xem danh sách hoặc chi tiết trận.

**Ba loại thời gian cần phân biệt:**
1. Thời điểm nội dung thay đổi: chỉ thay đổi khi giá trị thực tế của bản ghi thay đổi.
2. Thời điểm đồng bộ từng bản ghi: cập nhật khi bản ghi được lấy từ nguồn và xử lý thành công, kể cả nội dung không đổi.
3. Thời điểm đồng bộ thành công gần nhất: chỉ cập nhật khi toàn bộ lần chạy có trạng thái `Thành công`.

Nếu bản ghi không được lấy về hoặc xử lý thất bại, giữ nguyên thời điểm đồng bộ cũ của bản ghi đó.

### UC08 – Xem danh sách và hồ sơ đội bóng

**Actor:** Guest, User

**Mục tiêu:** Xem danh sách đội bóng và thông tin hồ sơ đội; xác định các giải đấu/mùa giải mà đội tham gia khi có dữ liệu trận đấu.

**Luồng chính:**
1. Actor truy cập khu vực Teams & Players.
2. Hệ thống truy vấn danh sách đội từ database.
3. Hiển thị danh sách.
4. Actor chọn một đội hoặc truy cập trực tiếp hồ sơ bằng ID.
5. Hệ thống truy vấn hồ sơ đội và các trận gần đây.
6. Hiển thị thông tin hiện có.

**Ngoại lệ chính:**
- Danh sách đội rỗng.
- ID hợp lệ nhưng không có đội tương ứng.
- Đội chưa có trận gần đây.
- Thiếu một số trường thông tin từ nguồn.
- Lỗi truy vấn danh sách, hồ sơ hoặc trận gần đây.

**Quy tắc đã chốt:**
- Team là dữ liệu dùng chung toàn hệ thống, không nhân bản theo giải đấu hoặc mùa giải.
- Việc tham gia CompetitionSeason được xác định từ các Match có Team là đội nhà hoặc đội khách; không tạo thực thể CompetitionTeam trong ERD Revision 4.
- Chỉ hiển thị dữ liệu thực sự được nguồn cung cấp và lưu trong database.
- Không suy diễn hoặc tự bổ sung dữ liệu.
- Không gọi API trực tiếp mỗi lần xem.
- Số lượng trận gần đây chưa được cố định.
- Không bao gồm hồ sơ cầu thủ, thống kê nâng cao hoặc phân tích phong độ đội bóng.
- Không bao gồm chức năng theo dõi đội, vì chức năng đó thuộc UC10.
- UC08 không phải điều kiện để UC10 hoạt động.

### UC09 – Tạo và xem phân tích AI sau trận

**DEFERRED – OUT OF MVP**

**Actor dự kiến:** Admin, Guest, User. **Actor phụ dự kiến:** AI Provider.

**Mục tiêu dài hạn:** Tạo, lưu phiên bản và hiển thị phân tích AI sau trận.

**Trạng thái phạm vi:** UC09/F06 được hoãn khỏi MVP theo quyết định Product Scope v0.5. Không triển khai controller, endpoint, giao diện, AI Provider integration hoặc lời gọi AI trong MVP. Các yêu cầu chi tiết bên dưới đây không phải tiêu chí nghiệm thu hiện tại; chỉ được dùng làm đầu vào review khi xem xét đưa AI Analysis trở lại roadmap.

**Định hướng nghiệp vụ đã lưu:**
- Chỉ xem xét phân tích sau trận.
- Dữ liệu bắt buộc dự kiến gồm hai đội, tỷ số hợp lệ, trạng thái đã kết thúc và thời điểm trận đấu.
- Dữ liệu sự kiện, đội hình và thống kê là dữ liệu bổ sung, chỉ sử dụng nếu nguồn cung cấp.
- Đầu ra dự kiến tách dữ kiện được xác nhận, nhận định có căn cứ và điều không thể kết luận.
- Backend phải là bên lấy dữ liệu, gọi AI Provider và kiểm tra kết quả; AI Provider không truy cập database.
- Cần xác minh quyền sử dụng dữ liệu, chi phí, giới hạn provider và cách kiểm chứng chất lượng trước khi triển khai.

### UC10 – Theo dõi và bỏ theo dõi đội bóng

**Actor:** User (bao gồm Admin)

**Mục tiêu:** Lưu danh sách đội bóng mà tài khoản đang theo dõi.

**Luồng theo dõi:**
1. User chọn thao tác theo dõi đội bóng.
2. Hệ thống xác định tài khoản từ session.
3. Kiểm tra quan hệ theo dõi.
4. Nếu đã tồn tại, xử lý theo A3.
5. Nếu chưa tồn tại, tạo quan hệ theo dõi.
6. Thông báo thành công.

**Luồng bỏ theo dõi:**
1. User chọn thao tác bỏ theo dõi.
2. Hệ thống xác định tài khoản từ session.
3. Kiểm tra quan hệ theo dõi.
4. Nếu chưa tồn tại, xử lý theo A4.
5. Nếu đã tồn tại, xóa quan hệ.
6. Thông báo thành công.

**Ngoại lệ A3 – Đội đã được theo dõi:**
- Không tạo quan hệ trùng.
- Không thay đổi dữ liệu.
- Thông báo đội đã được theo dõi.
- Kết thúc luồng tại thông báo này, không chạy tiếp thông báo thành công của Main Flow.

**Ngoại lệ A4 – Đội chưa được theo dõi:**
- Không xóa dữ liệu.
- Không thay đổi dữ liệu.
- Thông báo đội chưa được theo dõi.
- Kết thúc luồng tại thông báo này.

**Quy tắc đã chốt:**
- Guest không được sử dụng.
- UserId lấy từ session, không tin userId do frontend gửi.
- Mỗi tài khoản không được theo dõi trùng một đội.
- Danh sách theo dõi được lưu theo tài khoản và tồn tại sau đăng xuất/đăng nhập.
- Có thể thao tác tại các giao diện hiển thị đội bóng và hỗ trợ F09a.
- Không phụ thuộc UC08/F08.

### UC11 – Lọc trận đấu theo đội đang theo dõi

**Trạng thái phạm vi:** Được định nghĩa trong tài liệu use case nhưng hoãn khỏi MVP hiện tại; chỉ xem xét triển khai sau MVP. Không xây endpoint UC11 trong MVP.

**Actor:** User (bao gồm Admin)

**Mục tiêu:** Lọc các trận có ít nhất một đội mà tài khoản đang theo dõi.

**Preconditions:**
- User đã đăng nhập hợp lệ.
- Hệ thống có thể truy vấn danh sách đội bóng mà User đang theo dõi từ UC10; danh sách này có thể rỗng.

**Luồng chính:**
1. User truy cập chức năng lọc trận theo đội đang theo dõi.
2. Hệ thống lấy tài khoản từ session.
3. Truy vấn danh sách đội đang theo dõi.
4. Truy vấn dữ liệu trận đấu trong database.
5. Lọc trận có đội chủ nhà hoặc đội khách nằm trong danh sách theo dõi.
6. Nếu cả hai đội đều được theo dõi, trận chỉ xuất hiện một lần.
7. Hiển thị kết quả.

**Ngoại lệ chính:**
- Danh sách đội theo dõi rỗng: thông báo phù hợp.
- Có đội theo dõi nhưng không có trận phù hợp: thông báo không có trận.
- Lỗi truy vấn danh sách đội theo dõi.
- Lỗi truy vấn dữ liệu trận.

**Quy tắc đã chốt:**
- Phụ thuộc UC10/F09a, không phụ thuộc UC08/F08.
- Không gọi API mỗi lần lọc.
- Chỉ dùng dữ liệu trận đã lưu trong database.
- Một trận không được xuất hiện hai lần.
- Kết quả tuân theo phạm vi giải đấu, quy tắc hiển thị và sắp xếp của UC05, bao gồm cách hiển thị tỷ số khi có hoặc không có tỷ số.
- Freshness tiếp tục thuộc F05, không phải luồng lọc riêng.

### UC12 – Trang quản trị tổng hợp

**Actor:** Admin

**Mục tiêu:** Cung cấp khu vực quản trị tối thiểu để làm mới catalog, chọn mùa đồng bộ và theo dõi tiến trình.

**Trạng thái phạm vi:** Must trong MVP cho catalog và sync selection; không bao gồm quản lý AI Analysis.

**Các nhóm chức năng:**
1. Chủ động refresh catalog giải/mùa từ provider.
2. Bật/tắt từng CompetitionSeason được phép đồng bộ.
3. Xem trạng thái đồng bộ gần nhất và lịch sử theo giải/mùa.
4. Yêu cầu đồng bộ dữ liệu thông qua UC07.

**Luồng A – Xem trạng thái đồng bộ:**
1. Admin truy cập khu vực quản trị.
2. Hệ thống kiểm tra quyền ADMIN.
3. Truy vấn thông tin đồng bộ từ UC07/SyncRun.
4. Hiển thị trạng thái và thời gian tương ứng.

**Luồng B – Yêu cầu làm mới dữ liệu:**
1. Admin gửi yêu cầu làm mới.
2. Hệ thống kiểm tra quyền ADMIN.
3. Chuyển yêu cầu sang quy trình đồng bộ UC07.
4. UC07 thực hiện quy trình đã được đặc tả.
5. UC12 hiển thị kết quả thao tác.

**Luồng C – Làm mới catalog và chọn mùa đồng bộ:**
1. Admin chủ động yêu cầu làm mới catalog.
2. Hệ thống gọi provider, kiểm tra response và lưu các giải/mùa hợp lệ.
3. Admin bật/tắt từng CompetitionSeason cần đồng bộ.
4. Hệ thống chỉ cho phép tối đa một mùa được bật cho mỗi Competition.

**Ngoại lệ quan trọng:**
- Người không có quyền ADMIN bị từ chối truy cập.
- Một lần đồng bộ cùng phạm vi đang chạy: từ chối hoặc phản hồi trạng thái đang chạy; không tạo tiến trình chồng lấn.
- Đồng bộ thất bại hoặc thành công một phần: hiển thị đúng trạng thái UC07, không báo thành công đầy đủ.

**Quy tắc đã chốt:**
- Chỉ Admin truy cập.
- UC12 không tự triển khai quy trình đồng bộ; chỉ chuyển yêu cầu sang UC07.
- Thời gian và trạng thái lấy từ UC07/SyncRun, không tự tính lại.
- Không tự động đồng bộ khi Admin mở dashboard.
- Không có chức năng xem, tạo hoặc regenerate AI Analysis trong MVP.

## 3. Quy tắc dùng chung F05 – Data Freshness

**Trạng thái:** ĐẠT REVIEW

F05 không phải một Use Case độc lập. Đây là quy tắc dùng chung cho dữ liệu bóng đá được đồng bộ từ Football API.

**Ba trạng thái độ mới:**

| Trạng thái | Ý nghĩa |
|---|---|
| Mới | Dữ liệu nằm trong khoảng cập nhật kỳ vọng |
| Cũ | Dữ liệu vượt khoảng cập nhật kỳ vọng |
| Không xác định | Không đủ thông tin để xác định độ mới |

**Khi API gặp lỗi:**
- Vẫn hiển thị dữ liệu đã lưu nếu có.
- Gắn nhãn dữ liệu cũ.
- Hiển thị thời điểm cập nhật gần nhất.
- Không trình bày dữ liệu cũ như dữ liệu trực tiếp hoặc mới nhất.

**Ngưỡng cập nhật:** Chưa chốt. Sẽ xác định sau Technical Research, tùy theo từng loại dữ liệu.

**Phạm vi áp dụng:**
- Dữ liệu bóng đá được đồng bộ từ Football API.

---

## 4. Quan hệ nghiệp vụ giữa các Use Case

- UC01 → UC02 → UC03: các chức năng tài khoản.
- UC07 cung cấp dữ liệu bóng đá cho các chức năng đọc dữ liệu như UC04, UC05, UC06 và UC08.
- UC04 sử dụng dữ liệu lịch thi đấu/kết quả đã đồng bộ; không phụ thuộc AI Analysis.
- UC10 cung cấp dữ liệu theo dõi cho UC11.
- UC11 kế thừa phạm vi giải đấu, quy tắc hiển thị và sắp xếp của UC05.
- UC12 chuyển yêu cầu làm mới dữ liệu sang UC07.

- F05 là quy tắc dùng chung, không phải UC riêng.

## 5. Phạm vi MVP và phần mở rộng

| Chức năng | Requirement | Phân loại |
|---|---|---|
| Đăng ký, đăng nhập, đăng xuất | F01 | Must |
| Lịch thi đấu và kết quả theo catalog provider | F02 | Must |
| Chi tiết trận đấu cơ bản | F03 | Must |
| Đồng bộ Football API | F04 | Must |
| Data freshness và xử lý API lỗi | F05 | Must |
| Phân tích AI sau trận | F06 | Deferred, không thuộc MVP |
| Trang chủ đơn giản | F07 | Must |
| Danh sách/hồ sơ đội bóng | F08 | Should, có điều kiện |
| Theo dõi đội bóng | F09a | Should, ưu tiên cao, có điều kiện |
| Lọc trận theo đội theo dõi | F09b | Deferred, không thuộc MVP hiện tại |
| Trang quản trị catalog và sync selection tối thiểu | F10 | Must |

**Ngoài phạm vi hiện tại:**
- Hồ sơ và đánh giá cầu thủ nâng cao: Version 2.
- Community: Version 2.
- Tin tức/Discover: Version 3.
- Dự đoán trận đấu: Version 3.

## 6. Trạng thái và bước tiếp theo

| Hạng mục | Trạng thái |
|---|---|
| UC01–UC03: Authentication | APPROVED |
| UC04–UC06: Football Information | APPROVED |
| UC07: Data Synchronization | APPROVED |
| UC08: Teams & Players | APPROVED |
| UC09: AI Analysis | DEFERRED – OUT OF MVP |
| UC10: Follow Team | APPROVED |
| UC11: Followed Matches | DEFERRED FROM MVP |
| UC12: Administration | APPROVED |
| F05: Data Freshness | ĐẠT REVIEW |

**Bước tiếp theo:** Đồng bộ ERD/Design với phạm vi MVP đã điều chỉnh; giữ UC09 ở trạng thái Deferred, không triển khai AI trong MVP.

> ERD Revision 4 đang ở trạng thái DRAFT – Awaiting Review. Không coi các quan hệ, khóa ngoại hoặc thay đổi mô hình mới là APPROVED trước khi Project Owner xác nhận.