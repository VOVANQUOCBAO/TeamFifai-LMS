import 'package:flutter/foundation.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:timezone/timezone.dart' as tz;

import '../../../core/library_time.dart';
import '../../../data/models/library_models.dart';

class ReminderEvent {
  final int id;
  final String title, body, key;
  final DateTime? at;
  const ReminderEvent(this.id, this.title, this.body, this.key, this.at);
}

int reminderId(String key) {
  var hash = 0x811c9dc5;
  for (final c in key.codeUnits) {
    hash = ((hash ^ c) * 0x01000193) & 0x7fffffff;
  }
  return hash;
}

List<ReminderEvent> reminderPlan(String owner, List<Loan> loans, DateTime now) {
  final result = <ReminderEvent>[];
  for (final loan in loans.where((l) => l.trangThai == 'DANG_MUON')) {
    final key = '$owner/${loan.id}/${loan.hanTra.toIso8601String()}';
    final due = inVietnam(loan.hanTra);
    final overdue = tz.TZDateTime(
      vietnamZone,
      due.year,
      due.month,
      due.day + 1,
    );
    final dates = [
      loan.hanTra.subtract(const Duration(days: 2)),
      loan.hanTra,
      overdue,
    ];
    final titles = [
      'Sắp đến hạn trả: ${loan.nhanDe}',
      'Hôm nay là hạn trả: ${loan.nhanDe}',
      'Đã quá hạn trả: ${loan.nhanDe}',
    ];
    for (var i = 0; i < dates.length; i++) {
      final date = dates[i];
      if (date.isAfter(now)) {
        result.add(
          ReminderEvent(
            reminderId('$owner/${loan.id}/$i'),
            titles[i],
            'Hạn ${vietnamDate(loan.hanTra)}',
            '$key/$i',
            date,
          ),
        );
      } else if (i == 2) {
        result.add(
          ReminderEvent(
            reminderId('$owner/${loan.id}/$i'),
            titles[i],
            'Vui lòng trả sách. Hạn ${vietnamDate(loan.hanTra)}',
            '$key/$i',
            null,
          ),
        );
      }
    }
  }
  return result;
}

abstract class ReminderGateway {
  Future<bool> initialize();
  Future<void> clear();
  Future<void> deliver(ReminderEvent event);
}

class AndroidReminderGateway implements ReminderGateway {
  final FlutterLocalNotificationsPlugin plugin;
  bool _initialized = false;
  AndroidReminderGateway([FlutterLocalNotificationsPlugin? plugin])
    : plugin = plugin ?? FlutterLocalNotificationsPlugin();
  @override
  Future<bool> initialize() async {
    if (kIsWeb || defaultTargetPlatform != TargetPlatform.android) return false;
    await plugin.initialize(
      settings: const InitializationSettings(
        android: AndroidInitializationSettings('ic_notification'),
      ),
    );
    _initialized = true;
    final android = plugin
        .resolvePlatformSpecificImplementation<
          AndroidFlutterLocalNotificationsPlugin
        >();
    return await android?.requestNotificationsPermission() ?? false;
  }

  @override
  Future<void> clear() async {
    if (_initialized) await plugin.cancelAll();
  }

  @override
  Future<void> deliver(ReminderEvent e) async {
    const details = NotificationDetails(
      android: AndroidNotificationDetails(
        'teamfifai_due',
        'Nhắc hạn thư viện',
        channelDescription: 'Nhắc hạn trả sách đã đồng bộ trên thiết bị',
        importance: Importance.high,
        priority: Priority.high,
      ),
    );
    if (e.at == null) {
      await plugin.show(
        id: e.id,
        title: e.title,
        body: e.body,
        notificationDetails: details,
      );
    } else {
      await plugin.zonedSchedule(
        id: e.id,
        title: e.title,
        body: e.body,
        scheduledDate: tz.TZDateTime.from(e.at!, vietnamZone),
        notificationDetails: details,
        androidScheduleMode: AndroidScheduleMode.inexactAllowWhileIdle,
      );
    }
  }
}

class LoanReminders extends ChangeNotifier {
  final ReminderGateway gateway;
  final SharedPreferences prefs;
  bool enabled = false;
  String? notice;
  Future<void> _queue = Future.value();
  LoanReminders(this.gateway, this.prefs);
  Future<void> initialize() async {
    try {
      enabled = await gateway.initialize();
    } catch (_) {
      enabled = false;
    }
    if (!enabled) notice = 'Thông báo thiết bị chưa được bật. Hãy theo dõi banner hạn trả trong app.';
  }

  Future<void> _enqueue(Future<void> Function() action) {
    _queue = _queue.then((_) => action()).catchError((Object e) {
      notice = 'Chưa đồng bộ được nhắc hạn. Hãy kiểm tra hạn trả trong app.';
      notifyListeners();
    });
    return _queue;
  }

  Future<void> clear() => _enqueue(() async {
    try {
      await gateway.clear();
    } finally {
      await prefs.remove('teamfifai.reminders.owner');
      await prefs.remove('teamfifai.reminders.seen');
    }
  });
  Future<void> synchronize(String owner, List<Loan> loans, {DateTime? now}) =>
      _enqueue(() async {
        if (!enabled) return;
        final seen = prefs.getString('teamfifai.reminders.owner') == owner
            ? (prefs.getStringList('teamfifai.reminders.seen') ?? []).toSet()
            : <String>{};
        await gateway.clear();
        final events = reminderPlan(
          owner,
          loans,
          now ?? DateTime.now().toUtc(),
        );
        for (final event in events) {
          if (event.at == null && seen.contains(event.key)) continue;
          await gateway.deliver(event);
          if (event.at == null) seen.add(event.key);
        }
        final active = events.map((e) => e.key).toSet();
        await prefs.setString('teamfifai.reminders.owner', owner);
        await prefs.setStringList(
          'teamfifai.reminders.seen',
          seen.intersection(active).toList(),
        );
        notice = null;
        notifyListeners();
      });
}
