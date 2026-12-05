import 'dart:convert';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:teamfifai_client/core/errors/app_error.dart';
import 'package:teamfifai_client/core/network/api_service.dart';
import 'package:teamfifai_client/core/library_time.dart';
import 'package:teamfifai_client/data/models/library_models.dart';
import 'package:teamfifai_client/data/repositories/mock/mock_library_repository.dart';
import 'package:teamfifai_client/data/repositories/remote/live_library_repository.dart';
import 'package:teamfifai_client/features/notifications/services/loan_reminders.dart';
import 'package:teamfifai_client/features/reservations/screens/reservations_screen.dart';

Json read(String name) =>
    jsonDecode(File('assets/fixtures/$name.json').readAsStringSync()) as Json;

class DiskAssets extends Fake implements AssetBundle {
  @override
  Future<String> loadString(String key, {bool cache = true}) async =>
      File(key).readAsStringSync();
}

class FakeReminders implements ReminderGateway {
  final events = <ReminderEvent>[];
  int cleared = 0;
  bool permission = true;
  @override
  Future<bool> initialize() async => permission;
  @override
  Future<void> clear() async {
    cleared++;
    events.clear();
  }

  @override
  Future<void> deliver(ReminderEvent e) async {
    events.add(e);
  }
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const token = 'MOCK_TOKEN_BAN_DOC';
  const book = '30000000-0000-4000-8000-000000000001';
  test(
    'PATCH and DELETE are explicit, empty body is {}, 204 is supported',
    () async {
      final calls = <http.Request>[];
      final api = ApiService(
        Uri.parse('https://library.example/api/v1/'),
        MockClient((r) async {
          calls.add(r);
          return http.Response('', 204);
        }),
      );
      await api.request('dat-truoc/id', method: 'DELETE', token: 'jwt');
      await api.request('phieu-muon/id/gia-han', method: 'PATCH', token: 'jwt');
      expect(calls.map((r) => r.method), ['DELETE', 'PATCH']);
      expect(
        calls.every(
          (r) => r.body == '{}' && r.headers['Authorization'] == 'Bearer jwt',
        ),
        isTrue,
      );
    },
  );
  test('Live routes and schema for all new endpoints', () async {
    final requests = <http.Request>[];
    final repo = LiveLibraryRepository(
      ApiService(
        Uri.parse('https://library.example/api/v1/'),
        MockClient((r) async {
          requests.add(r);
          if (r.method == 'DELETE') return http.Response('', 204);
          dynamic data;
          if (r.url.path.contains('gia-han')) {
            data = read('renewable-loan')['data'];
          } else if (r.url.path.contains('/sach/')) {
            data = (read('catalog-details')['data'] as List).first;
          } else if (r.url.path.endsWith('/dat-truoc')) {
            data = (read('reservations')['data'] as List).first;
          } else if (r.url.path.endsWith('/cua-toi')) {
            data = read('reservations')['data'];
          } else if (r.url.path.endsWith('/lich-su')) {
            data = read('history')['data'];
          } else {
            data = read('fines')['data'];
          }
          return http.Response.bytes(
            utf8.encode(
              jsonEncode({
                'data': data,
                if (data is List)
                  'meta': {'page': 2, 'pageSize': 20, 'total': 21},
              }),
            ),
            200,
          );
        }),
      ),
    );
    await repo.bookDetail('jwt', book);
    await repo.reserve('jwt', book);
    await repo.myReservations('jwt', page: 2);
    await repo.cancelReservation('jwt', 'r1');
    await repo.renewLoan('jwt', 'l1');
    await repo.myHistory('jwt', page: 2);
    await repo.myFines('jwt', page: 2);
    expect(requests.map((r) => r.method), [
      'GET',
      'POST',
      'GET',
      'DELETE',
      'PATCH',
      'GET',
      'GET',
    ]);
    expect(jsonDecode(requests[1].body), {'sachId': book});
    expect(requests[2].url.queryParameters['page'], '2');
    expect(requests.last.url.path, '/api/v1/ban-doc/toi/phat');
  });
  test(
    'Partial create reservation response and absent optional book fields parse',
    () {
      final row =
          Map<String, dynamic>.from(
              (read('reservations')['data'] as List).first as Json,
            )
            ..remove('coTheHuy')
            ..remove('tacGia')
            ..remove('maCaBiet');
      expect(Reservation.fromJson(row).coTheHuy, isFalse);
      final b =
          Map<String, dynamic>.from(
              (read('catalog-details')['data'] as List).first as Json,
            )
            ..remove('anhBia')
            ..remove('isbn')
            ..remove('nxb');
      expect(BookDetail.fromJson(b).anhBia, isNull);
    },
  );
  test(
    'Mock reserve, duplicate, cancel and undo create genuine new state',
    () async {
      final repo = MockLibraryRepository(assets: DiskAssets());
      final r = await repo.reserve(token, book);
      await expectLater(
        repo.reserve(token, book),
        throwsA(
          isA<AppError>().having((e) => e.code, 'code', 'DA_CO_DAT_TRUOC'),
        ),
      );
      await repo.cancelReservation(token, r.id);
      final again = await repo.reserve(token, book);
      expect(again.id, isNot(r.id));
      expect(
        (await repo.myReservations(token)).data
            .where((r) => r.sachId == book && r.coTheHuy)
            .length,
        1,
      );
      await expectLater(
        repo.myReservations('another-user'),
        throwsA(isA<AppError>().having((e) => e.status, 'status', 401)),
      );
    },
  );
  test(
    'Held cancellation releases book; undo surfaces SACH_CON_BAN_RANH',
    () async {
      final repo = MockLibraryRepository(assets: DiskAssets());
      final held = (await repo.myReservations(token)).data
          .firstWhere((r) => r.trangThai == 'DANG_GIU');
      await repo.cancelReservation(token, held.id);
      await expectLater(
        repo.reserve(token, held.sachId),
        throwsA(
          isA<AppError>().having((e) => e.code, 'code', 'SACH_CON_BAN_RANH'),
        ),
      );
    },
  );
  test(
    'Renew adds exactly seven days once; history and fine sums use fixtures',
    () async {
      final repo = MockLibraryRepository(assets: DiskAssets());
      final loan = (await repo.myLoans(token)).data.last;
      final renewed = await repo.renewLoan(token, loan.id);
      expect(renewed.hanTra.difference(loan.hanTra), const Duration(days: 7));
      expect(renewed.soLanGiaHan, 1);
      await expectLater(
        repo.renewLoan(token, loan.id),
        throwsA(
          isA<AppError>().having((e) => e.code, 'code', 'GIA_HAN_KHONG_DUOC'),
        ),
      );
      expect((await repo.myHistory(token)).data.length, 3);
      expect(
        (await repo.myFines(token)).data
            .where((f) => !f.daThu)
            .fold<int>(0, (s, f) => s + f.soTien),
        9000,
      );
    },
  );
  test('Vietnam day boundary and expired countdown clamp at zero', () {
    expect(
      calendarDaysBetween(
        DateTime.parse('2026-12-05T16:59:00Z'),
        DateTime.parse('2026-12-05T17:01:00Z'),
      ),
      1,
    );
    expect(
      holdRemaining(DateTime.utc(2026, 1, 1), DateTime.utc(2026, 1, 2)),
      contains('Đã hết'),
    );
  });
  test('Reminder plan has stable IDs, two-day warning, due and next-calendar-day overdue', () {
    final loan = Loan.fromJson(read('renewable-loan')['data'] as Json);
    final events = reminderPlan('owner', [
      loan,
    ], loan.hanTra.subtract(const Duration(days: 3)));
    expect(events.length, 3);
    expect(events.first.at, loan.hanTra.subtract(const Duration(days: 2)));
    expect(events.last.at!.toUtc(), DateTime.utc(2026, 12, 8, 17));
    expect(
      events.first.id,
      reminderPlan('owner', [loan], DateTime.utc(2026, 1, 1)).first.id,
    );
    expect(
      events.first.id,
      isNot(reminderPlan('other', [loan], DateTime.utc(2026, 1, 1)).first.id),
    );
  });
  test(
    'Reminder resync replaces schedule, overdue emits once, logout clears',
    () async {
      SharedPreferences.setMockInitialValues({});
      final prefs = await SharedPreferences.getInstance();
      final gateway = FakeReminders();
      final reminders = LoanReminders(gateway, prefs);
      await reminders.initialize();
      final loan = Loan.fromJson(read('renewable-loan')['data'] as Json);
      await reminders.synchronize('owner', [
        loan,
      ], now: loan.hanTra.add(const Duration(days: 2)));
      expect(gateway.events.length, 1);
      await reminders.synchronize('owner', [
        loan,
      ], now: loan.hanTra.add(const Duration(days: 2)));
      expect(gateway.events, isEmpty);
      await reminders.synchronize('owner', [
        loan,
      ], now: loan.hanTra.subtract(const Duration(days: 3)));
      expect(gateway.events.length, 3);
      await reminders.synchronize('owner', []);
      expect(gateway.events, isEmpty);
      await reminders.clear();
      expect(prefs.getString('teamfifai.reminders.owner'), isNull);
    },
  );
  test('Denied notification permission exposes banner fallback', () async {
    SharedPreferences.setMockInitialValues({});
    final gateway = FakeReminders()..permission = false;
    final reminders = LoanReminders(
      gateway,
      await SharedPreferences.getInstance(),
    );
    await reminders.initialize();
    expect(reminders.enabled, isFalse);
    expect(reminders.notice, contains('banner'));
  });
}
