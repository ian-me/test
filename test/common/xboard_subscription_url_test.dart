import 'package:fl_clash/common/xboard_subscription_url.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test(
    'requests Meta-compatible Clash output and preserves other query data',
    () {
      final normalized = normalizeXboardSubscriptionUrl(
        'https://panel.example/api/v1/client/subscribe?token=abc123&filter=Japan&filter=US#keep',
      );
      final uri = Uri.parse(normalized);

      expect(uri.queryParameters['token'], 'abc123');
      expect(uri.queryParametersAll['filter'], ['Japan', 'US']);
      expect(uri.queryParameters['flag'], 'meta');
      expect(uri.queryParameters['types'], 'all');
      expect(uri.fragment, 'keep');
    },
  );

  test('replaces existing format parameters, including duplicates', () {
    final uri = Uri.parse(
      normalizeXboardSubscriptionUrl(
        'https://panel.example/api/v1/client/subscribe?token=abc&FLAG=clash&flag=singbox&types=ss',
      ),
    );

    expect(uri.queryParameters['token'], 'abc');
    expect(uri.queryParametersAll['flag'], ['meta']);
    expect(uri.queryParametersAll['types'], ['all']);
  });

  test('accepts a trailing slash on the XBoard endpoint', () {
    final uri = Uri.parse(
      normalizeXboardSubscriptionUrl(
        'https://panel.example/api/v1/client/subscribe/?token=abc',
      ),
    );

    expect(uri.queryParameters['flag'], 'meta');
    expect(uri.queryParameters['types'], 'all');
    expect(uri.path, '/api/v1/client/subscribe/');
  });

  test('leaves generic subscription URLs unchanged', () {
    const url = 'https://panel.example/subscription?token=abc';
    expect(normalizeXboardSubscriptionUrl(url), url);
  });
}
