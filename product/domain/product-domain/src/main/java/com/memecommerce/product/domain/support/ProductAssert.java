package com.memecommerce.product.domain.support;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ProductAssert {
  private ProductAssert() {}

  // RELEVANCE, LATEST, PRICE_ASC, PRICE_DESC
  private static final String DEFAULT_SORT = "RELEVANCE";
  private static final Integer DEFAULT_LIMIT = 20;

  // 일반적인 검증(필수 여부 말고 범위/상태 등)
  public static void require(boolean cond, String msg) {
    if (!cond) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, msg);
    }
  }

  // "필수 입력값" 전용 헬퍼
  public static void requireRequired(boolean cond, String fieldName) {
    if (!cond) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
  }

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
    return value;
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
    return value;
  }

  public static long requirePositive(String fieldName, long value) {
    if (value <= 0) {
      String msg = "%s는(은) 0보다 커야 합니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, msg);
    }
    return value;
  }

  public static ProductStatus requireStatus(String fieldName, ProductStatus value) {
    if (value != null) {
      return value;
    }

    if ("previousStatus".equals(fieldName)) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_RESTORE_PREVIOUS_STATUS_REQUIRED
      );
    }

    throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
  }

  public static ProductStatus requireSoftDeletableStatus(ProductStatus currentStatus) {
    // 1) 현재 상태 필수 검증
    ProductStatus expectedStatus = requireStatus("currentStatus", currentStatus);

    // 2) 이미 삭제된 상품인지 검증
    if (expectedStatus == ProductStatus.DELETED) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_DELETED);
    }

    // 3) 삭제 가능한 상품 상태인지 검증
    if (!ProductStatus.isAvailableDelete(expectedStatus)) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS
      );
    }

    return expectedStatus;
  }

  public static ProductStatus requireRestorableCurrentStatus(ProductStatus currentStatus) {
    // 1) 현재 상태 필수 검증
    ProductStatus expectedStatus = requireStatus("currentStatus", currentStatus);

    // 2) 삭제된 상품인지 검증
    if (expectedStatus != ProductStatus.DELETED) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_NOT_DELETED);
    }

    return expectedStatus;
  }

  public static ProductStatus requireRestorablePreviousStatus(ProductStatus previousStatus) {
    // 1) 이전 상태 필수 검증
    ProductStatus restoreStatus = requireStatus("previousStatus", previousStatus);

    // 2) 복원 가능한 이전 상태인지 검증
    if (!ProductStatus.isAvailableRestore(restoreStatus)) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID
      );
    }

    return restoreStatus;
  }

  public static String buildStatusCreatedAt(ProductStatus status, Instant now) {
    // 1) 상태 값 검증
    ProductStatus validStatus = requireStatus("status", status);

    // 2) 요청 시간 검증
    if (now == null) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_TIME_REQUIRED);
    }

    // 3) GSI 정렬키 생성
    return validStatus.getCode() + "#" + now.toEpochMilli();
  }

  private static String resolveSort(String value) {
    String normalized = normalize(value);
    return normalized == null ? DEFAULT_SORT : normalized;
  }

  private static Integer resolveLimit(String value) {
    if (value == null || value.isBlank()) {
      return DEFAULT_LIMIT;
    }

    try {
      return Integer.valueOf(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("limit은 숫자 형식이어야 합니다.");
    }
  }

  private static BigDecimal parseBigDecimal(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      return null;
    }

    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + "는 숫자 형식이어야 합니다.");
    }
  }

  private static List<String> parseTags(String value) {
    if (value == null || value.isBlank()) {
      return List.of();
    }

    return java.util.Arrays.stream(value.split(","))
        .map(String::trim)
        .filter(tag -> !tag.isBlank())
        .toList();
  }

  private static boolean isAllowedSort(String sort) {
    return "RELEVANCE".equals(sort)
        || "LATEST".equals(sort)
        || "PRICE_ASC".equals(sort)
        || "PRICE_DESC".equals(sort);
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }

  // 기존 유틸들은 그대로 두기
  public static boolean nonBlank(String s) {
    return s != null && !s.isBlank();
  }

  public static boolean isEmpty(List<?> xs) {
    return xs == null || xs.isEmpty();
  }

  public static <T> T coalesce(T a, T b) {
    return a != null ? a : b;
  }
}