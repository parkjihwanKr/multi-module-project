package com.memecommerce.user.port.identity;

public interface IdentityParser {
  String extractProviderNameOrNull(String identitiesJson);
  String extractSub(String idToken);
  String extractSubFromAccessToken(String accessToken);
}
