import 'package:dio/dio.dart';
import 'package:fl_clash/common/common.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

const _ippureInfoUrl = 'https://my.ippure.com/v1/info';

/// Fields currently documented by IPPure's beta `/v1/info` endpoint.
/// Optional fields stay null when omitted or changed by the service.
class IppureInfo {
  const IppureInfo({
    required this.ip,
    this.asn,
    this.asOrganization,
    this.country,
    this.countryCode,
    this.region,
    this.regionCode,
    this.city,
    this.fraudScore,
    this.isResidential,
    this.isBroadcast,
  });

  final String ip;
  final int? asn;
  final String? asOrganization;
  final String? country;
  final String? countryCode;
  final String? region;
  final String? regionCode;
  final String? city;
  final num? fraudScore;
  final bool? isResidential;
  final bool? isBroadcast;

  factory IppureInfo.fromJson(Map<String, dynamic> json) {
    final ip = json['ip'];
    if (ip is! String || ip.trim().isEmpty) {
      throw const FormatException('IPPure response did not include an IP.');
    }

    return IppureInfo(
      ip: ip.trim(),
      asn: json['asn'] is int ? json['asn'] as int : null,
      asOrganization: _optionalString(json['asOrganization']),
      country: _optionalString(json['country']),
      countryCode: _optionalString(json['countryCode']),
      region: _optionalString(json['region']),
      regionCode: _optionalString(json['regionCode']),
      city: _optionalString(json['city']),
      fraudScore: json['fraudScore'] is num ? json['fraudScore'] as num : null,
      isResidential: json['isResidential'] is bool
          ? json['isResidential'] as bool
          : null,
      isBroadcast: json['isBroadcast'] is bool
          ? json['isBroadcast'] as bool
          : null,
    );
  }

  static String? _optionalString(Object? value) =>
      value is String && value.trim().isNotEmpty ? value.trim() : null;
}

/// IPPure reports the public IP of the caller. This provider makes one GET per
/// app-session cache entry; it is refreshed only by an explicit user action.
final ippureInfoProvider = FutureProvider<IppureInfo>((ref) async {
  final cancelToken = CancelToken();
  ref.onDispose(cancelToken.cancel);
  final response = await request.dio.get<dynamic>(
    _ippureInfoUrl,
    cancelToken: cancelToken,
    options: Options(
      responseType: ResponseType.json,
      followRedirects: true,
      headers: const {'Accept': 'application/json'},
      receiveTimeout: const Duration(seconds: 15),
    ),
  );
  final data = response.data;
  if (data is! Map) {
    throw const FormatException('IPPure returned a non-object response.');
  }
  return IppureInfo.fromJson(Map<String, dynamic>.from(data));
});
