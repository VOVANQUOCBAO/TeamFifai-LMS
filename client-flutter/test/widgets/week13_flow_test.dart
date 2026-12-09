import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:teamfifai_client/core/config/app_config.dart';
import 'package:teamfifai_client/core/session/session_controller.dart';
import 'package:teamfifai_client/data/repositories/mock/mock_library_repository.dart';
import 'package:teamfifai_client/main.dart';

void main() {
  testWidgets(
    'Reader reserves, cancels and undoes, renews, and reads fines/history',
    (tester) async {
      tester.view.physicalSize = const Size(1080, 1920);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);
      SharedPreferences.setMockInitialValues({});
      final repo = MockLibraryRepository();
      final session = SessionController(
        await SharedPreferences.getInstance(),
        AppConfig(mode: 'mock', apiBaseUrl: ''),
        repo,
      );
      await tester.pumpWidget(LibraryApp(session: session));
      await tester.enterText(
        find.byType(TextFormField).at(0),
        'bandoc@thuviendemo.test',
      );
      await tester.enterText(find.byType(TextFormField).at(1), 'DemoLib!4211');
      await tester.tap(find.text('Đăng nhập'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Dế Mèn phiêu lưu ký'));
      await tester.pumpAndSettle();
      expect(find.text('Bản sách và vị trí kệ'), findsOneWidget);
      await tester.tap(find.widgetWithText(FilledButton, 'Đặt trước'));
      await tester.pump(const Duration(milliseconds: 400));
      await tester.tap(find.text('Xác nhận'));
      await tester.pumpAndSettle();
      expect(find.text('Chi tiết sách'), findsNothing);
      await tester.tap(find.text('Đặt trước'));
      await tester.pumpAndSettle();
      final card = find.ancestor(
        of: find.text('Dế Mèn phiêu lưu ký'),
        matching: find.byType(Card),
      );
      await tester.tap(
        find.descendant(of: card, matching: find.text('Hủy đặt trước')),
      );
      await tester.pump(const Duration(milliseconds: 400));
      await tester.tap(find.text('Xác nhận'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('HOÀN TÁC'));
      await tester.pumpAndSettle();
      final active = (await repo.myReservations(session.current!.token)).data
          .where((r) => r.nhanDe == 'Dế Mèn phiêu lưu ký' && r.coTheHuy);
      expect(active.length, 1);
      await tester.tap(find.text('Đang mượn'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Gia hạn'));
      await tester.pump(const Duration(milliseconds: 400));
      await tester.tap(find.text('Xác nhận'));
      await tester.pumpAndSettle();
      expect(find.text('Đã gia hạn 1/1'), findsOneWidget);
      expect(find.text('Gia hạn'), findsNothing);
      await tester.tap(find.byTooltip('Open navigation menu'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Phạt và lịch sử'));
      await tester.pumpAndSettle();
      expect(find.textContaining('9.000'), findsWidgets);
      await tester.tap(find.text('Lịch sử mượn'));
      await tester.pumpAndSettle();
      expect(find.textContaining('Trả quá hạn'), findsWidgets);
      await tester.binding.handlePopRoute();
      await tester.pumpAndSettle();
      expect(find.text('Sách đang mượn'), findsOneWidget);
      expect(find.text('Phạt và lịch sử'), findsNothing);
      expect(tester.takeException(), isNull);
      await tester.pumpWidget(const SizedBox.shrink());
      session.dispose();
    },
  );
}
