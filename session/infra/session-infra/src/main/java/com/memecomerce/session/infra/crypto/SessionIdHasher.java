package com.memecomerce.session.infra.crypto;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public final class SessionIdHasher {
  private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();

  private SessionIdHasher() {}

  public static String hash(String sessionId) {
    if (sessionId == null || sessionId.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "sessionId");
    }
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return BASE64_URL.encodeToString(digest.digest(sessionId.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new SessionCustomException(SessionExceptionCode.SESSION_ID_HASH_FAILED, e);
    }
  }
}
