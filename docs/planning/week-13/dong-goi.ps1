# Đóng gói tài liệu giao việc tuần 13 thành bốn zip, mỗi người một gói.
# Chạy từ thư mục bất kỳ:
#   pwsh -File docs/planning/week-13/dong-goi.ps1
# Nếu PDF đề tài không nằm cạnh repo, truyền đường dẫn:
#   pwsh -File docs/planning/week-13/dong-goi.ps1 -PdfPath "C:\duong\dan\DoAn_INT4211_QuanLyThuVienTruongHoc.pdf"

param(
    [string]$PdfPath = ''
)

$ErrorActionPreference = 'Stop'
$week = $PSScriptRoot
$repo = (Resolve-Path (Join-Path $week '..\..\..')).Path
$contracts = Join-Path $repo 'contracts'

if (-not $PdfPath) {
    $candidates = @(
        (Join-Path $week 'DoAn_INT4211_QuanLyThuVienTruongHoc.pdf'),
        (Join-Path (Split-Path $repo) 'DoAn_INT4211_QuanLyThuVienTruongHoc.pdf')
    )
    $PdfPath = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
}

if (-not (Test-Path $contracts)) { throw "Không thấy thư mục contracts/ tại $contracts" }
if (-not $PdfPath -or -not (Test-Path $PdfPath)) { throw 'Không tìm thấy PDF đề tài. Truyền -PdfPath.' }

$members = @(
    @{
        Folder = 'ThanhVien_1_Backend'
        Task   = '01_Nguoi1_BackendNenTang_Tuan13.md'
        Branch = 'member1/backend'
        Intro  = @'
# Thành viên 1 — Backend nền tảng

1. Đọc `QuyUocChung_Tuan13.md`.
2. Bộ `contracts/` trong gói là v1.0.0 (bản đang chạy trên repo). Người 2 phát hành v1.1.0 trong ngày đầu; trước đó bám đặc tả ở mục 5 của `00_TongHop_Tuan13.md`, sau đó `git fetch origin && git rebase origin/main` để lấy bộ mới — không chép tay.
3. Đọc `00_TongHop_Tuan13.md` (hợp đồng API, số nghiệp vụ, kịch bản demo) rồi làm theo `01_Nguoi1_BackendNenTang_Tuan13.md`.
4. Đọc `05_QuyTrinhGitHubVaNghiemThu_Tuan13.md` để thao tác đúng nhánh và bàn giao.
5. Đối chiếu PDF đề tài trong thư mục khi cần kiểm tra yêu cầu của giảng viên.

Tuần 13 bạn lo: dữ liệu mẫu 300 nhan đề / 700 bản / 200 bạn đọc, ảnh bìa trên Supabase Storage, bốn báo cáo `/bao-cao/*`, và hạ tầng gọi job hết giữ 48 giờ. Không làm phần lưu thông (trả, gia hạn, đặt trước, phạt) và không sửa hai app.

Làm trên nhánh `member1/backend` tách từ `origin/main`. Khi xong, push code và tạo `docs/handoff/tuan13-p1.md`, rồi gửi tên nhánh + commit bàn giao cho người 2. Người 2 ghép hệ thống, chạy lại kiểm thử và deploy.
'@
    },
    @{
        Folder = 'ThanhVien_2_TichHop'
        Task   = '02_Nguoi2_BackendNghiepVu_Tuan13.md'
        Branch = 'member2/integration'
        Intro  = @'
# Thành viên 2 — Backend nghiệp vụ và tích hợp

1. Đọc `QuyUocChung_Tuan13.md`.
2. Bạn là chủ bộ `contracts/` v1.1.0: phát hành nó lên `main` trong ngày đầu (openapi, fixtures, policies, api.md, business-rules, decisions), gắn tag `contract-v1.1.0`.
3. Đọc `00_TongHop_Tuan13.md` rồi làm theo `02_Nguoi2_BackendNghiepVu_Tuan13.md`.
4. Đọc `05_QuyTrinhGitHubVaNghiemThu_Tuan13.md` — đây là quy trình bạn sẽ dùng để nhận ba nhánh còn lại.
5. Đối chiếu PDF đề tài trong thư mục, đặc biệt mục "Điểm nhấn kỹ thuật" của đề 21.

Thứ tự ưu tiên trong tuần: hợp đồng v1.1.0 → trả sách + phạt bậc thang → gia hạn → đặt trước/giữ 48 giờ/phát sách → thu phạt → job → ghép ba nhánh và demo trên bản deploy.

Làm trên nhánh `member2/integration`. Ba nhánh của người 1, 3, 4 phải được ghép theo đúng thứ tự trong file 05, chạy lại `verify_contracts.py` và `npm test` sau mỗi lần ghép, rồi mới merge `main` và gắn tag `week13-demo`.
'@
    },
    @{
        Folder = 'ThanhVien_3_Android'
        Task   = '03_Nguoi3_AndroidAdmin_Tuan13.md'
        Branch = 'member3/android'
        Intro  = @'
# Thành viên 3 — Android Admin

1. Đọc `QuyUocChung_Tuan13.md`.
2. Bộ `contracts/` trong gói là v1.0.0 (bản đang chạy trên repo). Người 2 phát hành v1.1.0 trong ngày đầu; trước đó bám đặc tả ở mục 5 của `00_TongHop_Tuan13.md`, sau đó `git fetch origin && git rebase origin/main` để lấy bộ mới — không chép tay.
3. Đọc `00_TongHop_Tuan13.md` (JSON của các API mới) rồi làm theo `03_Nguoi3_AndroidAdmin_Tuan13.md`.
4. Đọc `05_QuyTrinhGitHubVaNghiemThu_Tuan13.md` để thao tác đúng nhánh và bàn giao.
5. Đối chiếu PDF đề tài, mục C.1 (mười yêu cầu của app Admin) khi cần kiểm tra.

Tuần 13 bạn làm bốn màn còn thiếu của luồng lưu thông — Phiếu mượn, Nhận trả (kèm phạt), Hàng đợi/phát sách, Thu phạt — thay màn Báo cáo bằng biểu đồ thật, và phân quyền hai vai trò. Không chờ backend: dựng giao diện bằng mock từ JSON trong file task trước, chuyển sang live khi API trả 200.

Làm trên nhánh `member3/android` tách từ `origin/main`. Push code và `docs/handoff/tuan13-p3.md`, gửi tên nhánh + commit cho người 2.
'@
    },
    @{
        Folder = 'ThanhVien_4_Flutter'
        Task   = '04_Nguoi4_FlutterClient_Tuan13.md'
        Branch = 'member4/flutter'
        Intro  = @'
# Thành viên 4 — Flutter Client

1. Đọc `QuyUocChung_Tuan13.md`.
2. Bộ `contracts/` trong gói là v1.0.0 (bản đang chạy trên repo). Người 2 phát hành v1.1.0 trong ngày đầu; trước đó bám đặc tả ở mục 5 của `00_TongHop_Tuan13.md`, sau đó `git fetch origin && git rebase origin/main` để lấy bộ mới — không chép tay.
3. Đọc `00_TongHop_Tuan13.md` (JSON của các API mới) rồi làm theo `04_Nguoi4_FlutterClient_Tuan13.md`.
4. Đọc `05_QuyTrinhGitHubVaNghiemThu_Tuan13.md` để thao tác đúng nhánh và bàn giao.
5. Đối chiếu PDF đề tài, mục C.2 (mười yêu cầu của app Client) khi cần kiểm tra.

Tuần 13 bạn làm: chi tiết sách (ảnh bìa, vị trí kệ, số bản rảnh), đặt trước theo nhan đề, "đặt trước của tôi" với vị trí hàng đợi + đếm ngược 48 giờ + hoàn tác, gia hạn, phạt và lịch sử, nhắc hạn trên máy. Sửa `ApiService` để hỗ trợ PATCH/DELETE trước khi làm màn mới. Không chờ backend: dựng giao diện bằng mock từ JSON trong file task trước.

Làm trên nhánh `member4/flutter` tách từ `origin/main`. Push code và `docs/handoff/tuan13-p4.md`, gửi tên nhánh + commit cho người 2.
'@
    }
)

$shared = @(
    'QuyUocChung_Tuan13.md',
    '00_TongHop_Tuan13.md',
    '05_QuyTrinhGitHubVaNghiemThu_Tuan13.md'
)

$staging = Join-Path $env:TEMP ('week13-pack-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $staging -Force | Out-Null
$utf8 = New-Object System.Text.UTF8Encoding($false)

foreach ($m in $members) {
    $pack = Join-Path $staging $m.Folder
    New-Item -ItemType Directory -Path $pack -Force | Out-Null

    [System.IO.File]::WriteAllText((Join-Path $pack 'BAT_DAU_TAI_DAY.md'), ($m.Intro -replace "`r`n", "`n"), $utf8)

    foreach ($f in $shared) { Copy-Item (Join-Path $week $f) (Join-Path $pack $f) }
    Copy-Item (Join-Path $week $m.Task) (Join-Path $pack $m.Task)
    Copy-Item $contracts (Join-Path $pack 'contracts') -Recurse
    Copy-Item $PdfPath (Join-Path $pack (Split-Path $PdfPath -Leaf))

    $zip = Join-Path $week ($m.Folder + '.zip')
    if (Test-Path $zip) { Remove-Item $zip -Force }
    Compress-Archive -Path $pack -DestinationPath $zip -CompressionLevel Optimal
    "{0,-28} {1,7:N0} KB  ({2} tệp)" -f ($m.Folder + '.zip'), ((Get-Item $zip).Length / 1KB), (Get-ChildItem $pack -Recurse -File).Count
}

Remove-Item -Recurse -Force $staging
'Đóng gói xong bốn tệp trong docs/planning/week-13/'
