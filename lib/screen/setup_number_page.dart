import 'package:flutter/material.dart';
import '../../services/local_storage_service.dart';
import './sadaqah_page.dart';

class SetupNumberPage extends StatefulWidget {
  const SetupNumberPage({super.key});

  @override
  State<SetupNumberPage> createState() => _SetupNumberPageState();
}

class _SetupNumberPageState extends State<SetupNumberPage> {
  final TextEditingController _controller = TextEditingController();
  String? _error;
  bool _saving = false;

  @override
  Widget build(BuildContext context) {
    const bg = Color(0xFF1B1C1F);

    return Scaffold(
      backgroundColor: bg,
      body: Center(
        child: Container(
          margin: const EdgeInsets.symmetric(horizontal: 24),
          padding: const EdgeInsets.all(24),
          decoration: BoxDecoration(
            color: const Color(0xFF242529),
            borderRadius: BorderRadius.circular(24),
            boxShadow: const [
              BoxShadow(
                color: Colors.black54,
                blurRadius: 24,
                offset: Offset(0, 12),
              ),
            ],
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Text(
                'Enter Kiosk Number',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: Colors.white,
                  fontWeight: FontWeight.w800,
                  fontSize: 22,
                ),
              ),
              const SizedBox(height: 12),
              Text(
                'This tablet will be locked to this kiosk number.',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: Colors.white.withOpacity(0.75),
                  fontSize: 14,
                ),
              ),
              const SizedBox(height: 20),
              TextField(
                controller: _controller,
                keyboardType: TextInputType.number,
                style: const TextStyle(color: Colors.white),
                decoration: InputDecoration(
                  hintText: 'e.g. 101',
                  hintStyle: const TextStyle(color: Colors.white54),
                  errorText: _error,
                  filled: true,
                  fillColor: const Color(0xFF303238),
                  border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(16),
                    borderSide: BorderSide.none,
                  ),
                  contentPadding: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 14,
                  ),
                ),
              ),
              const SizedBox(height: 20),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: _saving
                      ? null
                      : () async {
                          final value = _controller.text.trim();

                          if (value.isEmpty) {
                            setState(() {
                              _error = 'Please enter a number';
                            });
                            return;
                          }

                          setState(() {
                            _error = null;
                            _saving = true;
                          });

                          try {
                            await LocalStorageService.saveKioskNumber(value);

                            if (!mounted) return;

                            // Navigate to SadaqahPage and replace this screen
                            Navigator.of(context).pushReplacement(
                              MaterialPageRoute(
                                builder: (_) => const SadaqahPage(),
                              ),
                            );
                          } catch (e) {
                            if (!mounted) return;
                            setState(() {
                              _saving = false;
                              _error = 'Failed to save: $e';
                            });
                          }
                        },
                  style: ElevatedButton.styleFrom(
                    backgroundColor: const Color(0xFF1EF17F),
                    foregroundColor: Colors.black,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(999),
                    ),
                    padding: const EdgeInsets.symmetric(
                      horizontal: 24,
                      vertical: 12,
                    ),
                  ),
                  child: _saving
                      ? const SizedBox(
                          height: 18,
                          width: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            valueColor:
                                AlwaysStoppedAnimation<Color>(Colors.black),
                          ),
                        )
                      : const Text(
                          'Continue',
                          style: TextStyle(
                            fontWeight: FontWeight.w700,
                            fontSize: 16,
                          ),
                        ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
