package com.memecommerce.platform.lambda.http.auth;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OriginValidatorTest {
  @Test
  void missingAndDisallowedOriginsRemainForbidden() {
    for (var headers : java.util.List.of(Map.<String, String>of(), Map.of("Origin", "https://evil.example"))) {
      var exception = assertThrows(GlobalCustomException.class,
          () -> OriginValidator.requireAllowedOrigin(headers, "https://app.example"));
      assertEquals(403, exception.getHttpStatus());
      assertEquals(GlobalExceptionCode.ORIGIN_FORBIDDEN.getErrorCode(), exception.getErrorCode());
    }
  }

  @Test
  void malformedOriginAndMissingServerConfigurationHaveDifferentStatuses() {
    assertEquals(400, assertThrows(GlobalCustomException.class,
        () -> OriginValidator.requireAllowedOrigin(Map.of("Origin", "invalid"), "https://app.example")).getHttpStatus());
    assertEquals(500, assertThrows(GlobalCustomException.class,
        () -> OriginValidator.requireAllowedOrigin(Map.of("Origin", "https://app.example"), "")).getHttpStatus());
    assertDoesNotThrow(() -> OriginValidator.requireAllowedOrigin(
        Map.of("origin", "HTTPS://APP.EXAMPLE"), "https://app.example"));
  }
}
