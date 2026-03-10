import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'screen/sadaqah_page.dart';
import 'services/local_storage_service.dart';
import 'screen/setup_number_page.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProviderScope(child: CharityApp()));
}

class CharityApp extends StatelessWidget {
  const CharityApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Mithqal — Sadaqah',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(useMaterial3: true),
      home: const StartupGate(),
    );
  }
}

class StartupGate extends StatelessWidget {
  const StartupGate({super.key});

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<String?>(
      future: LocalStorageService.getKioskNumber(),
      builder: (context, snapshot) {
        if (snapshot.connectionState != ConnectionState.done) {
          return const Scaffold(
            body: Center(child: CircularProgressIndicator()),
          );
        }

        final number = snapshot.data;
        final hasNumber = number != null && number.isNotEmpty;

        if (!hasNumber) {
          // First-time setup: no number stored yet
          return const SetupNumberPage();
        }

        // Number exists -> unlock SadaqahPage
        return const SadaqahPage();
      },
    );
  }
}
