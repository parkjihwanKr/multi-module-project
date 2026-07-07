package com.memecommerce.user.port.auth.callback.usecase.command;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public class AuthCallbackCommand {
  private final Map<String, String> queryParams;
  private final String functionVersion;
  private final long startNano;

  @Builder
  private AuthCallbackCommand(
      Map<String, String> queryParams, String functionVersion, long startNano) {
    this.queryParams = normalizeQueryParams(queryParams);
    this.functionVersion = functionVersion;
    this.startNano = requirePositive("startNano", startNano);
  }

  private static Map<String, String> normalizeQueryParams(Map<String, String> queryParams) {
    Map<String, String> safe = (queryParams == null) ? Collections.emptyMap() : queryParams;
    return Collections.unmodifiableMap(new HashMap<>(safe));
  }

  private static long requirePositive(String fieldName, long value) {
    if (value <= 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static AuthCallbackCommand of(
      Map<String, String> queryParams, String functionVersion, long startNano) {
    return AuthCallbackCommand.builder()
        .queryParams(queryParams)
        .functionVersion(functionVersion)
        .startNano(startNano)
        .build();
  }
}
