import 'package:flutter/material.dart';

import '../../core/errors/app_error.dart';
import '../../core/session/session_controller.dart';

Future<T?> confirmedAction<T>(
  BuildContext context,
  SessionController session, {
  required String title,
  required String description,
  required Future<T> Function(String token) action,
}) async {
  final token = session.current?.token;
  final agreed = await showDialog<bool>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(title),
      content: Text(description),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(c, false),
          child: const Text('Để sau'),
        ),
        FilledButton(
          onPressed: () => Navigator.pop(c, true),
          child: const Text('Xác nhận'),
        ),
      ],
    ),
  );
  if (!context.mounted ||
      agreed != true ||
      token == null ||
      session.current?.token != token) {
    return null;
  }
  return runAction(context, session, () => action(token));
}

Future<T?> runAction<T>(
  BuildContext context,
  SessionController session,
  Future<T> Function() action,
) async {
  final token = session.current?.token;
  try {
    final result = await action();
    if (!context.mounted || token != session.current?.token) return null;
    return result;
  } catch (e) {
    if (!context.mounted || token != session.current?.token) return null;
    if (e is AppError && e.isExpired) {
      await session.logout(expired: true);
    } else {
      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(errorMessage(e))));
    }
    return null;
  }
}

String errorMessage(Object? e) => e is AppError
    ? e.message
    : 'Không tải được dữ liệu. Kiểm tra kết nối và thử lại.';

class FailureView extends StatelessWidget {
  final Object? error;
  final VoidCallback retry;
  const FailureView({super.key, required this.error, required this.retry});
  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.all(24),
    child: Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        const Icon(Icons.cloud_off_outlined, size: 40),
        const SizedBox(height: 12),
        Text(errorMessage(error), textAlign: TextAlign.center),
        TextButton(onPressed: retry, child: const Text('Thử lại')),
      ],
    ),
  );
}

class BookCover extends StatelessWidget {
  final String? url;
  final double height;
  const BookCover({super.key, required this.url, this.height = 200});
  @override
  Widget build(BuildContext context) {
    final placeholder = ColoredBox(
      color: Theme.of(context).colorScheme.primaryContainer,
      child: const Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.menu_book, size: 44),
            SizedBox(height: 8),
            Text('Chưa có ảnh bìa'),
          ],
        ),
      ),
    );
    return SizedBox(
      height: height,
      width: double.infinity,
      child: ClipRRect(
        borderRadius: BorderRadius.circular(16),
        child: url == null || url!.isEmpty
            ? placeholder
            : Image.network(
                url!,
                fit: BoxFit.contain,
                loadingBuilder: (_, child, progress) => progress == null
                    ? child
                    : const Center(child: CircularProgressIndicator()),
                errorBuilder: (_, error, stack) => placeholder,
              ),
      ),
    );
  }
}

String vnd(int amount) =>
    '${amount.toString().replaceAllMapped(RegExp(r'(\d)(?=(\d{3})+(?!\d))'), (m) => '${m[1]}.')} đ';
