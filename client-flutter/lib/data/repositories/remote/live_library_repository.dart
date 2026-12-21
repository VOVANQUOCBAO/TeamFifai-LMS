import '../../../core/network/api_service.dart';
import '../../../core/errors/app_error.dart';
import '../../models/library_models.dart';
import '../library_repository.dart';

class LiveLibraryRepository implements LibraryRepository {
  Map<String, String> _page(int page) => {'page': '$page', 'pageSize': '20'};
  @override
  Future<BookDetail> bookDetail(String token, String sachId) => _parse(
    api.request('sach/${Uri.encodeComponent(sachId)}', token: token),
    (j) => BookDetail.fromJson(j['data'] as Json),
  );
  @override
  Future<Reservation> reserve(String token, String sachId) => _parse(
    api.request(
      'dat-truoc',
      method: 'POST',
      token: token,
      body: {'sachId': sachId},
    ),
    (j) => Reservation.fromJson(j['data'] as Json),
  );
  @override
  Future<PageResult<Reservation>> myReservations(
    String token, {
    int page = 1,
  }) => _parse(
    api.request('dat-truoc/cua-toi', token: token, query: _page(page)),
    (j) => PageResult.fromJson(j, Reservation.fromJson),
  );
  @override
  Future<void> cancelReservation(String token, String id) async {
    await api.request(
      'dat-truoc/${Uri.encodeComponent(id)}',
      method: 'DELETE',
      token: token,
      body: {},
    );
  }

  @override
  Future<Loan> renewLoan(String token, String id) => _parse(
    api.request(
      'phieu-muon/${Uri.encodeComponent(id)}/gia-han',
      method: 'PATCH',
      token: token,
      body: {},
    ),
    (j) => Loan.fromJson(j['data'] as Json),
  );
  @override
  Future<PageResult<Loan>> myHistory(String token, {int page = 1}) => _parse(
    api.request('ban-doc/toi/lich-su', token: token, query: _page(page)),
    (j) => PageResult.fromJson(j, Loan.fromJson),
  );
  @override
  Future<PageResult<Fine>> myFines(String token, {int page = 1}) => _parse(
    api.request('ban-doc/toi/phat', token: token, query: _page(page)),
    (j) => PageResult.fromJson(j, Fine.fromJson),
  );
  final ApiService api;
  LiveLibraryRepository(this.api);
  Future<T> _parse<T>(Future<Json> request, T Function(Json) parse) async {
    final json = await request;
    try {
      return parse(json);
    } on FormatException {
      throw const AppError(
        'INVALID_RESPONSE',
        'Dữ liệu máy chủ không đúng hợp đồng.',
      );
    } on TypeError {
      throw const AppError(
        'INVALID_RESPONSE',
        'Dữ liệu máy chủ không đúng hợp đồng.',
      );
    }
  }

  @override
  Future<LoginResult> login(String email, String password) => _parse(
    api.request(
      'auth/dang-nhap',
      method: 'POST',
      body: {'email': email, 'matKhau': password},
    ),
    (j) => LoginResult.fromJson(j['data'] as Json),
  );
  @override
  Future<PageResult<Book>> books(
    String token, {
    String keyword = '',
    String? phanLoai,
    int page = 1,
  }) => _parse(
    api.request(
      'sach',
      token: token,
      query: {
        'tuKhoa': keyword,
        'phanLoai': ?phanLoai,
        'page': '$page',
        'pageSize': '20',
      },
    ),
    (j) => PageResult.fromJson(j, Book.fromJson),
  );
  @override
  Future<List<Category>> categories(String token) => _parse(
    api.request('phan-loai', token: token),
    (j) =>
        (j['data'] as List).map((e) => Category.fromJson(e as Json)).toList(),
  );
  @override
  Future<PageResult<Loan>> myLoans(String token, {int page = 1}) => _parse(
    api.request(
      'ban-doc/toi/dang-muon',
      token: token,
      query: {'page': '$page', 'pageSize': '20'},
    ),
    (j) => PageResult.fromJson(j, Loan.fromJson),
  );
}
