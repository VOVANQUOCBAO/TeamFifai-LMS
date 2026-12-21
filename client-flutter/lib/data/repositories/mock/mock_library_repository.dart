import 'dart:convert';

import 'package:flutter/services.dart';

import '../../../core/errors/app_error.dart';
import '../../models/library_models.dart';
import '../library_repository.dart';

class MockLibraryRepository implements LibraryRepository {
  final AssetBundle assets;
  Future<void>? _ready;
  late List<Json> _catalog, _reservations, _loans;
  int _sequence = 100;
  Future<void> _initialize() => _ready ??= _initializeFixtures();
  Future<void> _initializeFixtures() async {
    final catalog = await _fixture('catalog-details');
    _catalog = (catalog['data'] as List).cast<Json>();
    final shift = DateTime.now().toUtc().difference(
      DateTime.parse(catalog['demoAnchor'] as String),
    );
    _reservations = ((await _fixture('reservations'))['data'] as List)
        .cast<Json>();
    for (final r in _reservations) {
      for (final key in ['datLuc', 'giuDenLuc']) {
        if (r[key] != null) {
          r[key] = DateTime.parse(r[key] as String)
              .add(shift)
              .toUtc()
              .toIso8601String();
        }
      }
    }
    _loans = ((await _fixture('my-loans-after-loan'))['data'] as List)
        .cast<Json>();
    final renewable = (await _fixture('renewable-loan'))['data'] as Json;
    for (final key in ['muonLuc', 'hanTra']) {
      renewable[key] = DateTime.parse(renewable[key] as String)
          .add(shift)
          .toUtc()
          .toIso8601String();
    }
    _loans.add(renewable);
  }

  @override
  Future<BookDetail> bookDetail(String token, String sachId) async {
    await _reader(token);
    await _initialize();
    return BookDetail.fromJson(_book(sachId));
  }

  Json _book(String id) => _catalog.firstWhere(
    (b) => b['id'] == id,
    orElse: () => throw const AppError(
      'KHONG_TIM_THAY',
      'Không tìm thấy sách.',
      status: 404,
    ),
  );
  @override
  Future<Reservation> reserve(String token, String sachId) async {
    await _reader(token);
    await _initialize();
    final b = _book(sachId);
    if ((b['soBanRanh'] as int) > 0) {
      throw const AppError(
        'SACH_CON_BAN_RANH',
        'Sách còn bản rảnh, không cần đặt trước.',
        status: 409,
      );
    }
    if (_reservations.any(
      (r) =>
          r['sachId'] == sachId &&
          ['DANG_CHO', 'DANG_GIU'].contains(r['trangThai']),
    )) {
      throw const AppError(
        'DA_CO_DAT_TRUOC',
        'Bạn đã có lượt đặt trước cho nhan đề này.',
        status: 409,
      );
    }
    final r = <String, dynamic>{
      'id':
          '90000000-0000-4000-8000-${(_sequence++).toString().padLeft(12, '0')}',
      'sachId': sachId,
      'nhanDe': b['nhanDe'],
      'tacGia': b['tacGia'],
      'thuTu': 1,
      'trangThai': 'DANG_CHO',
      'datLuc': DateTime.now().toUtc().toIso8601String(),
      'giuDenLuc': null,
      'banSachId': null,
      'maCaBiet': null,
      'coTheHuy': true,
    };
    _reservations.insert(0, r);
    return Reservation.fromJson(r);
  }

  @override
  Future<PageResult<Reservation>> myReservations(
    String token, {
    int page = 1,
  }) async {
    await _reader(token);
    await _initialize();
    return _page(_reservations.map(Reservation.fromJson).toList(), page);
  }

  @override
  Future<void> cancelReservation(String token, String id) async {
    await _reader(token);
    await _initialize();
    final r = _reservations.firstWhere(
      (r) => r['id'] == id,
      orElse: () => throw const AppError(
        'KHONG_TIM_THAY',
        'Không tìm thấy lượt đặt.',
        status: 404,
      ),
    );
    if (r['coTheHuy'] != true) {
      throw const AppError(
        'DAT_TRUOC_DA_HUY',
        'Lượt đặt không còn có thể hủy.',
        status: 409,
      );
    }
    if (r['trangThai'] == 'DANG_GIU') {
      final book = _book(r['sachId'] as String);
      book['soBanRanh'] = (book['soBanRanh'] as int) + 1;
      for (final copy in (book['banSach'] as List).cast<Json>()) {
        if (copy['id'] == r['banSachId']) copy['trangThai'] = 'RANH';
      }
    }
    r['trangThai'] = 'DA_HUY';
    r['coTheHuy'] = false;
    r['thuTu'] = 0;
  }

  @override
  Future<Loan> renewLoan(String token, String id) async {
    await _reader(token);
    await _initialize();
    final row = _loans.firstWhere(
      (r) => r['id'] == id,
      orElse: () => throw const AppError(
        'KHONG_TIM_THAY',
        'Không tìm thấy phiếu mượn.',
        status: 404,
      ),
    );
    final loan = Loan.fromJson(row);
    if (loan.trangThai != 'DANG_MUON' ||
        loan.soLanGiaHan >= 1 ||
        !loan.hanTra.isAfter(DateTime.now().toUtc())) {
      throw const AppError(
        'GIA_HAN_KHONG_DUOC',
        'Phiếu đã quá hạn hoặc đã dùng hết lượt gia hạn.',
        status: 409,
      );
    }
    row['hanTra'] = loan.hanTra.add(const Duration(days: 7)).toIso8601String();
    row['soLanGiaHan'] = 1;
    return Loan.fromJson(row);
  }

  @override
  Future<PageResult<Loan>> myHistory(String token, {int page = 1}) async {
    await _reader(token);
    return _page(
      ((await _fixture('history'))['data'] as List)
          .map((e) => Loan.fromJson(e as Json))
          .toList(),
      page,
    );
  }

  @override
  Future<PageResult<Fine>> myFines(String token, {int page = 1}) async {
    await _reader(token);
    return _page(
      ((await _fixture('fines'))['data'] as List)
          .map((e) => Fine.fromJson(e as Json))
          .toList(),
      page,
    );
  }

  MockLibraryRepository({AssetBundle? assets}) : assets = assets ?? rootBundle;
  Future<Json> _read(String name) async =>
      jsonDecode(await assets.loadString('assets/$name')) as Json;
  Future<Json> _fixture(String name) => _read('fixtures/$name.json');
  Future<LoginResult> _reader(String token) async {
    final user = LoginResult.fromJson(
      (await _fixture('login-ban_doc'))['data'] as Json,
    );
    if (token != user.token) {
      throw const AppError(
        'TOKEN_KHONG_HOP_LE',
        'Phiên đăng nhập không hợp lệ.',
        status: 401,
      );
    }
    return user;
  }

  @override
  Future<LoginResult> login(String email, String password) async {
    final accounts = (await _read('demo-ids.json'))['demoAccounts'] as List;
    final matching = accounts.where(
      (a) => a['email'] == email && a['matKhau'] == password,
    );
    if (matching.isEmpty) {
      throw const AppError(
        'SAI_THONG_TIN_DANG_NHAP',
        'Email hoặc mật khẩu không đúng.',
        status: 401,
      );
    }
    final account = matching.first as Json;
    if (account['vaiTro'] != 'BAN_DOC') {
      throw const AppError(
        'KHONG_CO_QUYEN',
        'Ứng dụng này dành cho tài khoản bạn đọc.',
        status: 403,
      );
    }
    return LoginResult.fromJson(
      (await _fixture('login-ban_doc'))['data'] as Json,
    );
  }

  PageResult<T> _page<T>(List<T> all, int page) => PageResult(
    all.skip((page - 1) * 20).take(20).toList(),
    page: page,
    pageSize: 20,
    total: all.length,
  );
  @override
  Future<PageResult<Book>> books(
    String token, {
    String keyword = '',
    String? phanLoai,
    int page = 1,
  }) async {
    await _reader(token);
    await _initialize();
    final all = _catalog.map(Book.fromJson).toList();
    final term = keyword.trim().toLowerCase();
    return _page(
      all
          .where(
            (b) =>
                (phanLoai == null || b.phanLoaiId == phanLoai) &&
                '${b.nhanDe} ${b.tacGia}'.toLowerCase().contains(term),
          )
          .toList(),
      page,
    );
  }

  /// Ba phân loại gốc trong backend/seed.sql.
  @override
  Future<List<Category>> categories(String token) async {
    await _reader(token);
    return [
      for (final (i, (ma, ten)) in const [
        ('KH', 'Khoa học'),
        ('KN', 'Kỹ năng'),
        ('VH', 'Văn học'),
      ].indexed)
        Category.fromJson({
          'id': '40000000-0000-4000-8000-00000000000${const [2, 3, 1][i]}',
          'ma': ma,
          'ten': ten,
        }),
    ];
  }

  @override
  Future<PageResult<Loan>> myLoans(String token, {int page = 1}) async {
    final user = await _reader(token);
    final accounts = (await _read('demo-ids.json'))['demoAccounts'] as List;
    final account = accounts.cast<Json>().singleWhere(
      (a) => a['userId'] == user.nguoiDung.id,
    );
    await _initialize();
    final all = _loans.map(Loan.fromJson).toList();
    return _page(
      all.where((loan) => loan.banDocId == account['banDocId']).toList(),
      page,
    );
  }
}
