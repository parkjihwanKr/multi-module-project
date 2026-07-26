package com.memecomerce.session.infra.crypto;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.kms.KmsClient;
import software.amazon.awssdk.services.kms.model.DecryptRequest;
import software.amazon.awssdk.services.kms.model.EncryptRequest;

public final class KmsSessionRefreshTokenCipher implements SessionRefreshTokenCipher {
  private static final String PREFIX = "kms:v1:";
  private static final String CONTEXT_PURPOSE = "session-refresh-token";
  private static final Logger LOG = Logger.getLogger(KmsSessionRefreshTokenCipher.class.getName());

  private final KmsClient kmsClient;
  private final String keyId;

  public KmsSessionRefreshTokenCipher(KmsClient kmsClient, String keyId) {
    if (kmsClient == null) {
      throw new SessionCustomException(SessionExceptionCode.KMS_CLIENT_REQUIRED);
    }
    if (keyId == null || keyId.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.KMS_KEY_REQUIRED);
    }
    this.kmsClient = kmsClient;
    this.keyId = keyId;
  }

  @Override
  public String encrypt(String refreshToken, String userSub, String sessionType) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "refreshToken");
    }
    requireContext(userSub, "userSub");
    requireContext(sessionType, "sessionType");

    long encryptStartedAt = System.nanoTime();
    try {
      SdkBytes ciphertext =
          kmsClient
              .encrypt(
                  EncryptRequest.builder()
                      .keyId(keyId)
                      .plaintext(SdkBytes.fromUtf8String(refreshToken))
                      .encryptionContext(context(userSub, sessionType))
                      .build())
              .ciphertextBlob();
      return PREFIX + Base64.getEncoder().encodeToString(ciphertext.asByteArray());
    } catch (RuntimeException e) {
      throw new SessionCustomException(
          SessionExceptionCode.REFRESH_TOKEN_ENCRYPTION_FAILED, e);
    } finally {
      logElapsed("kms-encrypt", encryptStartedAt);
    }
  }

  @Override
  public String decrypt(String storedRefreshToken, String userSub, String sessionType) {
    if (storedRefreshToken == null || storedRefreshToken.isBlank()) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION, "refreshToken");
    }
    if (!storedRefreshToken.startsWith(PREFIX)) {
      return storedRefreshToken;
    }
    requireContext(userSub, "userSub");
    requireContext(sessionType, "sessionType");

    try {
      byte[] ciphertext =
          Base64.getDecoder().decode(storedRefreshToken.substring(PREFIX.length()));
      SdkBytes plaintext =
          kmsClient
              .decrypt(
                  DecryptRequest.builder()
                      .keyId(keyId)
                      .ciphertextBlob(SdkBytes.fromByteArray(ciphertext))
                      .encryptionContext(context(userSub, sessionType))
                      .build())
              .plaintext();
      return new String(plaintext.asByteArray(), StandardCharsets.UTF_8);
    } catch (RuntimeException e) {
      throw new SessionCustomException(
          SessionExceptionCode.REFRESH_TOKEN_DECRYPTION_FAILED, e);
    }
  }

  private static Map<String, String> context(String userSub, String sessionType) {
    return Map.of(
        "purpose", CONTEXT_PURPOSE,
        "userSub", userSub,
        "sessionType", sessionType);
  }

  private static void requireContext(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }

  private static void logElapsed(String step, long startedAt) {
    LOG.info(
        () ->
            "Session elapsed. step="
                + step
                + ", elapsedMs="
                + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
  }
}
