# GitHub và cách người 2 nhận toàn bộ phần đã xong — tuần 13

## 0. Trạng thái repo trước khi bắt đầu

`main` hôm nay là bản tuần 11 đã tích hợp: backend deploy thật (6 API + `/health`), Android 3 màn, Flutter 3 màn, `schema.sql` + `seed.sql` chạy lại được, `npm test` 14/14, `flutter analyze` sạch. Xem [báo cáo tích hợp tuần 11](../../integration/README.md).

Ba nhánh cũ `member1/backend`, `member3/android`, `member4/flutter` **đã lỗi thời** (nằm sau `main` gần 30 commit). Không dùng lại; tuần này mỗi người tạo nhánh mới từ `origin/main`.

Người 2 cập nhật `main` lên bản tuần 13 đầu tiên (tài liệu kế hoạch + bộ `contracts/` v1.1.0), gắn tag `contract-v1.1.0`, rồi thông báo URL repo và tag cho nhóm. Đó là commit gốc cho cả bốn nhánh.

## 1. Mỗi người bắt đầu

```bash
git clone https://github.com/VOVANQUOCBAO/TeamFifai-LMS.git
cd TeamFifai-LMS
git fetch --all
git switch -c member1/backend origin/main      # người 3: member3/android, người 4: member4/flutter
python contracts/verify_contracts.py           # phải in OK trước khi làm bất cứ gì
```

Người 2 làm trên `member2/integration` (nhánh đang giữ bản deploy Render):

```bash
git switch -c member2/integration origin/main   # hoặc fetch nhánh cũ rồi rebase lên main
```

## 2. Trong lúc làm

- Chỉ `git add` file thuộc phạm vi của mình (bảng phạm vi trong [quy ước chung](QuyUocChung_Tuan13.md)). Kiểm `git diff --cached` trước khi commit.
- Commit theo từng việc có ý nghĩa, không gộp một commit khổng lồ cuối tuần. Tối thiểu 3 commit/tuần/người.
- Trước khi push: `git fetch origin` và `git rebase origin/main` nếu `main` đã có commit mới (ví dụ bộ `contracts/` v1.1.0). Không `merge main` vào nhánh mình để tránh lịch sử rối.
- `contracts/` là bộ chung: **không commit sửa đổi** trong đó. Phát hiện thiếu/sai thì báo người 2, người 2 phát hành phiên bản mới.

```bash
git push -u origin member1/backend
```

## 3. Bàn giao

Tạo `docs/handoff/tuan13-pN.md` (N = 1, 3, 4) với nội dung ở mục "Handoff bắt buộc" của quy ước chung, commit riêng sau cùng, rồi gửi trong nhóm:

```text
Nhánh: member1/backend @ <hash commit code>
Bàn giao: <hash commit handoff>
Đã xong: …
Chưa xong: …
Cách kiểm: <lệnh + kết quả>
```

Commit handoff ghi hash của commit **code** trước đó, không ghi hash chính nó.

## 4. Người 2 ghép hệ thống

Chạy trên working tree sạch, **trên nhánh `member2/integration`**, không chạy trên `main`:

```bash
git fetch origin
git switch member2/integration
git merge --no-ff origin/member1/backend
python contracts/verify_contracts.py && (cd backend && npm test)
git merge --no-ff origin/member3/android
git merge --no-ff origin/member4/flutter
```

Thứ tự cố định: **người 1 → người 3 → người 4 → phần của người 2**. Kiểm từng bước xanh rồi mới sang bước sau; dừng ngay khi một bước đỏ.

Luật xử lý conflict:

| File | Luật |
|---|---|
| `backend/src/app.js` | Giữ **đủ** mọi dòng mount: `loans`, `reservations`, `fines`, `reports`, `storage`, `jobs`. Không bỏ dòng của ai |
| `backend/package.json` | Hợp cả hai: script `db:seed:*` của người 1 + dependency cần cho nghiệp vụ của người 2 |
| `backend/seed.sql` | Lấy bản của người 2 (sửa số phạt), giữ nguyên các dòng seed cũ |
| `pubspec.yaml`, `build.gradle`, `settings.gradle` | Hợp (union) dependency, không chọn một bên |
| File trong thư mục của một người | Người đó quyết. Người 2 chỉ sửa khi lỗi tích hợp do chính mình và **phải ghi rõ trong commit + báo người sở hữu** |

Kiểm sau khi ghép xong:

```bash
python contracts/verify_contracts.py
cd backend && npm test && cd ..
cd client-flutter && flutter analyze && flutter test && cd ..
cd admin-android && ./gradlew.bat testDebugUnitTest assembleDebug -PappMode=live -PapiBaseUrl=https://teamfifai-lms-api.onrender.com/api/v1/
```

Sau đó deploy nhánh tích hợp lên Render (Blueprint đã có `render.yaml`), xác nhận commit đang chạy khớp commit đã nghiệm thu, chạy kịch bản demo 8 bước trên bản live, rồi:

```bash
git switch main
git merge --no-ff member2/integration
git tag -a week13-demo -m "Ban chay duoc tuan 13: tra sach, dat truoc giu 48 gio, phat bac thang"
git push origin main --tags
```

Push nhánh tích hợp **không** tự cập nhật `main` và cũng không tự có nghĩa Render đã cập nhật. Phải kiểm `GET /health` và một endpoint mới trên URL thật.

## 5. Cấu hình build mà app phải hỗ trợ

Android (thư mục `admin-android/`, chạy trên đường dẫn không dấu):

```powershell
.\gradlew.bat assembleDebug -PappMode=live -PapiBaseUrl=https://teamfifai-lms-api.onrender.com/api/v1/
```

Flutter (thư mục `client-flutter/`):

```bash
flutter pub get
flutter analyze
flutter test
flutter build apk --debug --dart-define=APP_MODE=live --dart-define=API_BASE_URL=https://teamfifai-lms-api.onrender.com/api/v1/
```

Không sửa mã nguồn để đổi môi trường. Nếu app không đọc được tham số này, đó là lỗi cần sửa trong phạm vi người 3/4.

## 6. Nghiệm thu cuối cùng của người 2

- [ ] `contracts/` v1.1.0 giống hệt trên bốn nhánh; `verify_contracts.py` in OK.
- [ ] `schema.sql` + `seed.sql` + seed platform + seed circulation chạy trên DB trống, không lỗi; đủ 300 nhan đề / 700 bản / 200 bạn đọc / 400 phiếu / 40 lượt đặt trước.
- [ ] 12 endpoint mới + 4 báo cáo + job chạy trên Internet; `/health` 200.
- [ ] Gọi API cần đăng nhập không kèm token → 401; gọi API quản trị bằng token `BAN_DOC` → 403.
- [ ] Kịch bản demo 8 bước đạt trên bản deploy (mượn → thấy phiếu ở Flutter → đặt trước khi hết bản → trả có phạt → giữ 48 giờ → hủy/đếm ngược → phát sách → báo cáo).
- [ ] Trả sách tính đúng bậc thang: 4 ngày = 9.000đ, 12 ngày = 37.000đ.
- [ ] Hai app build `live` cùng URL, cùng DB; thêm dữ liệu ở Admin thấy ngay ở Client.
- [ ] Android: ≥ 6 màn, 2 RecyclerView, 1 biểu đồ, dialog xác nhận, đủ ba trạng thái, xoay màn hình không mất dữ liệu.
- [ ] Flutter: ≥ 6 màn, 2 `ListView.builder` từ API, SnackBar có Hoàn tác, `flutter analyze` không lỗi.
- [ ] Không có `501` còn lại trên các API của tuần 13.
- [ ] Không có `.env`, khóa hay chuỗi kết nối thật trong repo (kể cả lịch sử commit của tuần này).
- [ ] `README.md` có URL API, tài khoản thử nghiệm mỗi vai trò, cách chạy từng phần; `docs/submission/artifacts.md` ghi vị trí APK.
- [ ] Mỗi người có commit thật bằng tài khoản riêng; tag `week13-demo` đã gắn.

Mức "phần của tôi đã xong" và mức "hệ thống đã chạy thật" được ghi riêng. Người 2 là người xác nhận mức thứ hai.

## 7. Lỗi thường gặp khi ghép

| Hiện tượng | Nguyên nhân thường gặp | Xử lý |
|---|---|---|
| `verify_contracts.py` báo lệch checksum | Ai đó sửa `contracts/` trên nhánh riêng | Không merge phần đó; người 2 phát hành bản đúng, người kia rebase |
| `npm test` hỏng sau khi ghép | Test còn khẳng định "20 sách" hoặc "12.000đ" | Người 2 cập nhật test theo dữ liệu mới (đã ghi trong file 02) |
| App vẫn hiện dữ liệu demo | Build thiếu `-PappMode=live` / `--dart-define APP_MODE=live` | Build lại đúng lệnh mục 5; kiểm nhãn DEMO đã mất |
| Render trả 502 sau deploy | Thiếu biến môi trường (`DATABASE_URL`, `JWT_SECRET`, `SUPABASE_*`, `JOB_SECRET`) | Xem tab Logs; bổ sung Environment rồi deploy lại |
| Lần gọi đầu chậm ~1 phút | Render free ngủ sau 15 phút | Gọi `/health` 3 phút trước khi demo |
| Android không build được vì đường dẫn có dấu | AGP từ chối đường dẫn Unicode trên Windows | Clone/copy sang thư mục không dấu (`C:\dev\teamfifai`) |

Tham khảo kỹ thuật: [git-merge](https://git-scm.com/docs/git-merge), [OpenAPI 3.0.3](https://spec.openapis.org/oas/v3.0.3.html), [Render Blueprint](https://render.com/docs/blueprint-spec).
