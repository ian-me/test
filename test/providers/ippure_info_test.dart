import 'package:fl_clash/providers/ippure_info.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('IppureInfo.fromJson', () {
    test('parses documented IPPure fields without inventing values', () {
      final result = IppureInfo.fromJson({
        'ip': '203.0.113.7',
        'asn': 64500,
        'asOrganization': 'Example ISP',
        'country': 'Japan',
        'countryCode': 'JP',
        'region': 'Tokyo',
        'regionCode': '13',
        'city': 'Tokyo',
        'fraudScore': 27,
        'isResidential': false,
        'isBroadcast': true,
      });

      expect(result.ip, '203.0.113.7');
      expect(result.asn, 64500);
      expect(result.asOrganization, 'Example ISP');
      expect(result.countryCode, 'JP');
      expect(result.fraudScore, 27);
      expect(result.isResidential, isFalse);
      expect(result.isBroadcast, isTrue);
    });

    test('keeps omitted or changed optional fields unavailable', () {
      final result = IppureInfo.fromJson({'ip': '203.0.113.7'});

      expect(result.asn, isNull);
      expect(result.fraudScore, isNull);
      expect(result.isResidential, isNull);
      expect(result.isBroadcast, isNull);
      expect(result.country, isNull);
    });

    test('rejects a response without a usable IP', () {
      expect(
        () => IppureInfo.fromJson({'fraudScore': 12}),
        throwsFormatException,
      );
      expect(() => IppureInfo.fromJson({'ip': '  '}), throwsFormatException);
    });
  });
}
