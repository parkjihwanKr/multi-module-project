package com.memecommerce.common.api.mapper;

// common:api
public final class DomainErrorHttpMapper {
  private DomainErrorHttpMapper() {}

  public static int toStatusCode(String domainErrorCode) {
    if (domainErrorCode == null || domainErrorCode.isBlank()) {
      return 500;
    }

    String code = domainErrorCode.toUpperCase();

    // 1) 특정 키워드 검사, HTTP Status 결정
    return switch (matchCategory(code)) {
      case NOT_FOUND -> 404;
      case UNAUTHORIZED -> 401;
      case FORBIDDEN -> 403;
      case CONFLICT -> 409;
      case BAD_REQUEST -> 400;
      default -> 500;
    };
  }
  private enum Category {
    NOT_FOUND, UNAUTHORIZED, FORBIDDEN, CONFLICT, BAD_REQUEST, UNKNOWN;
  }

  private static Category matchCategory(String code) {
    // 순서는 중요함 (NOT_FOUND가 INVALID보다 먼저 검사되어야 하는 경우 등)
    if (code.contains("NOT_FOUND")) return Category.NOT_FOUND;

    if (code.contains("UNAUTHORIZED") || code.contains("UNAUTHENTICATED"))
      return Category.UNAUTHORIZED;

    if (code.contains("FORBIDDEN"))
      return Category.FORBIDDEN;

    if (code.contains("CONFLICT") || code.contains("ALREADY") || code.contains("DUPLICATE"))
      return Category.CONFLICT;

    if (code.contains("INVALID")
        || code.contains("BAD_REQUEST")
        || code.contains("ILLEGAL")
        || code.contains("VALID")) // VALIDATION_ERROR 등
      return Category.BAD_REQUEST;

    return Category.UNKNOWN;
  }
}
