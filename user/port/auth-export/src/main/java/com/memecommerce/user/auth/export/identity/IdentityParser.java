package com.memecommerce.user.auth.export.identity;

public interface IdentityParser {
  String extractProviderNameOrNull(String identitiesJson);
  String extractSub(String idToken);
  String extractSubFromAccessToken(String accessToken);
}
