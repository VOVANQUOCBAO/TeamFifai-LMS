import 'package:timezone/data/latest.dart' as tzdata;
import 'package:timezone/timezone.dart' as tz;

final tz.Location vietnamZone = _loadZone();
tz.Location _loadZone() {
  tzdata.initializeTimeZones();
  return tz.getLocation('Asia/Ho_Chi_Minh');
}

DateTime inVietnam(DateTime value) => tz.TZDateTime.from(value, vietnamZone);
String vietnamDate(DateTime value) {
  final d = inVietnam(value);
  String two(int n) => n.toString().padLeft(2, '0');
  return '${two(d.day)}/${two(d.month)}/${d.year} ${two(d.hour)}:${two(d.minute)}';
}

int calendarDaysBetween(DateTime from, DateTime to) {
  final a = inVietnam(from), b = inVietnam(to);
  return DateTime.utc(
    b.year,
    b.month,
    b.day,
  ).difference(DateTime.utc(a.year, a.month, a.day)).inDays;
}
