import 'dart:async';

import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';

import 'core/config/app_config.dart';
import 'core/network/api_service.dart';
import 'core/session/session_controller.dart';
import 'data/repositories/mock/mock_library_repository.dart';
import 'data/repositories/remote/live_library_repository.dart';
import 'features/auth/screens/login_screen.dart';
import 'features/catalog/screens/books_screen.dart';
import 'features/loans/screens/loans_screen.dart';
import 'features/reservations/screens/reservations_screen.dart';
import 'features/history/screens/fines_history_screen.dart';
import 'features/notifications/services/loan_reminders.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  try {
    final config = AppConfig.fromEnvironment();
    final repository = config.isMock
        ? MockLibraryRepository()
        : LiveLibraryRepository(ApiService(config.baseUrl, http.Client()));
    final prefs = await SharedPreferences.getInstance();
    final reminders = LoanReminders(AndroidReminderGateway(), prefs);
    await reminders.initialize();
    final session = SessionController(
      prefs,
      config,
      repository,
      reminders: reminders,
    );
    await session.restore();
    if (session.current == null) await reminders.clear();
    runApp(LibraryApp(session: session));
  } catch (_) {
    runApp(
      const MaterialApp(
        home: Scaffold(
          body: Center(
            child: Padding(
              padding: EdgeInsets.all(24),
              child: Text(
                'Không thể khởi động. Kiểm tra APP_MODE (mock/live), API_BASE_URL HTTPS kết thúc /api/v1/ và bộ nhớ thiết bị.',
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class LibraryApp extends StatefulWidget {
  final SessionController session;
  const LibraryApp({super.key, required this.session});
  @override
  State<LibraryApp> createState() => _LibraryAppState();
}

class _LibraryAppState extends State<LibraryApp> with WidgetsBindingObserver {
  Timer? _expiryTimer;
  String? _lastToken;
  void _sessionChanged() {
    final token = widget.session.current?.token;
    if (token != _lastToken) {
      _lastToken = token;
      unawaited(widget.session.refreshReminders());
    }
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    widget.session.addListener(_sessionChanged);
    _sessionChanged();
    _expiryTimer = Timer.periodic(
      const Duration(seconds: 30),
      (_) => widget.session.checkExpiry(),
    );
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      widget.session.checkExpiry();
      unawaited(widget.session.refreshReminders());
    }
  }

  @override
  void dispose() {
    _expiryTimer?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    widget.session.removeListener(_sessionChanged);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'TeamFifai Library',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF176B5B)),
      scaffoldBackgroundColor: const Color(0xFFF6F8F5),
      inputDecorationTheme: const InputDecorationTheme(
        border: OutlineInputBorder(),
        filled: true,
        fillColor: Colors.white,
      ),
      appBarTheme: const AppBarTheme(
        centerTitle: false,
        backgroundColor: Color(0xFFF6F8F5),
      ),
    ),
    home: ListenableBuilder(
      listenable: widget.session,
      builder: (context, _) {
        // Replacing the Navigator removes every private route when the session ends.
        final user = widget.session.current?.nguoiDung.id;
        return _SessionNavigator(
          key: ValueKey(user ?? 'signed-out'),
          session: widget.session,
        );
      },
    ),
  );
}

class _SessionNavigator extends StatefulWidget {
  final SessionController session;
  const _SessionNavigator({super.key, required this.session});
  @override
  State<_SessionNavigator> createState() => _SessionNavigatorState();
}

class _SessionNavigatorState extends State<_SessionNavigator> {
  final _navigator = GlobalKey<NavigatorState>();
  @override
  Widget build(BuildContext context) => NavigatorPopHandler<void>(
    onPopWithResult: (_) => _navigator.currentState!.pop(),
    child: Navigator(
      key: _navigator,
      onGenerateRoute: (_) => MaterialPageRoute<void>(
        builder: (_) => widget.session.current == null
            ? LoginScreen(session: widget.session)
            : ReaderHome(session: widget.session),
      ),
    ),
  );
}

class ReaderHome extends StatefulWidget {
  final SessionController session;
  const ReaderHome({super.key, required this.session});
  @override
  State<ReaderHome> createState() => _ReaderHomeState();
}

class _ReaderHomeState extends State<ReaderHome> {
  int _selected = 0;
  bool _loggingOut = false;
  void _history() {
    Navigator.pop(context);
    Navigator.push<void>(
      context,
      MaterialPageRoute(
        builder: (_) => FinesHistoryScreen(session: widget.session),
      ),
    );
  }

  void _profile() {
    Navigator.pop(context);
    final user = widget.session.current!.nguoiDung;
    Navigator.push<void>(
      context,
      MaterialPageRoute(
        builder: (_) => Scaffold(
          appBar: AppBar(title: const Text('Thông tin tài khoản')),
          body: ListView(
            padding: const EdgeInsets.all(24),
            children: [
              const Icon(Icons.account_circle_outlined, size: 64),
              const SizedBox(height: 16),
              Text(
                user.hoTen,
                style: Theme.of(context).textTheme.headlineSmall,
              ),
              const Text('Vai trò: Bạn đọc'),
              const SizedBox(height: 20),
              const Text(
                'Mã thẻ, lớp và hạn thẻ chưa được API hiện tại cung cấp. Vui lòng liên hệ thủ thư để kiểm tra.',
              ),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _logout() async {
    setState(() => _loggingOut = true);
    try {
      await widget.session.logout();
    } catch (_) {
      if (!mounted) return;
      setState(() => _loggingOut = false);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Không xóa được phiên. Vui lòng thử lại.'),
        ),
      );
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    drawer: Drawer(
      child: SafeArea(
        child: ListView(
          children: [
            DrawerHeader(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Icon(Icons.local_library_outlined, size: 40),
                  const SizedBox(height: 16),
                  Text(widget.session.current?.nguoiDung.hoTen ?? ''),
                  const Text('TeamFifai Library'),
                ],
              ),
            ),
            ListTile(
              leading: const Icon(Icons.receipt_long),
              title: const Text('Phạt và lịch sử'),
              onTap: _history,
            ),
            ListTile(
              leading: const Icon(Icons.person_outline),
              title: const Text('Thông tin tài khoản'),
              onTap: _profile,
            ),
            if (widget.session.config.isMock)
              const ListTile(
                leading: Icon(Icons.science_outlined),
                title: Text('Phiên bản demo'),
              ),
            ListTile(
              leading: const Icon(Icons.logout),
              title: const Text('Đăng xuất'),
              onTap: _loggingOut
                  ? null
                  : () {
                      Navigator.pop(context);
                      _logout();
                    },
            ),
          ],
        ),
      ),
    ),
    appBar: AppBar(
      title: const Text('TeamFifai Library'),
      actions: [
        if (widget.session.config.isMock) const Chip(label: Text('DEMO')),
        IconButton(
          tooltip: 'Đăng xuất',
          onPressed: _loggingOut ? null : _logout,
          icon: const Icon(Icons.logout),
        ),
      ],
    ),
    body: SafeArea(
      child: switch (_selected) {
        0 => BooksScreen(session: widget.session),
        1 => LoansScreen(session: widget.session),
        _ => ReservationsScreen(session: widget.session),
      },
    ),
    bottomNavigationBar: NavigationBar(
      selectedIndex: _selected,
      onDestinationSelected: (i) => setState(() => _selected = i),
      destinations: const [
        NavigationDestination(
          icon: Icon(Icons.menu_book_outlined),
          selectedIcon: Icon(Icons.menu_book),
          label: 'Tra cứu sách',
        ),
        NavigationDestination(
          icon: Icon(Icons.bookmark_outline),
          selectedIcon: Icon(Icons.bookmark),
          label: 'Đang mượn',
        ),
        NavigationDestination(
          icon: Icon(Icons.hourglass_empty),
          selectedIcon: Icon(Icons.hourglass_full),
          label: 'Đặt trước',
        ),
      ],
    ),
  );
}
