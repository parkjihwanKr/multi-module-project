package com.memecommerce.user.port.cognito.identity;

/** Cognito trigger identities attribute에서 provider 이름만 추출한다. */
public interface CognitoIdentityProviderNameParser {
  String extractProviderNameOrNull(String identitiesJson);
}
