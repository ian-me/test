/// Helpers for importing XBoard subscriptions as Clash/Mihomo profiles.
///
/// XBoard exposes several client formats through the same endpoint. Request
/// its Meta-compatible Clash response without changing the user's token or
/// unrelated query parameters.
String normalizeXboardSubscriptionUrl(String input) {
  final uri = Uri.tryParse(input);
  if (uri == null || !uri.hasAuthority) return input;

  final path = uri.path.replaceFirst(RegExp(r'/+$'), '').toLowerCase();
  if (!path.endsWith('/api/v1/client/subscribe')) return input;

  final query =
      <String, dynamic>{
          for (final entry in uri.queryParametersAll.entries)
            entry.key: entry.value,
        }
        ..removeWhere(
          (key, _) =>
              key.toLowerCase() == 'flag' || key.toLowerCase() == 'types',
        )
        ..['flag'] = 'meta'
        ..['types'] = 'all';

  return uri.replace(queryParameters: query).toString();
}
