package com.memecommerce.product.domain.support;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

public class ProductAssert {

  private ProductAssert() {
  }

  private static final String DEFAULT_SORT = "RELEVANCE";
  private static final Integer DEFAULT_LIMIT = 20;

  public static void require(boolean condition, ProductExceptionCode exceptionCode) {
    if (!condition) {
      throw new ProductCustomException(exceptionCode);
    }
  }

  public static void require(
      boolean condition,
      ProductExceptionCode exceptionCode,
      String message
  ) {
    if (!condition) {
      throw new ProductCustomException(exceptionCode, message);
    }
  }

  public static void requireRequired(boolean condition, String fieldName) {
    if (!condition) {
      throwRequiredField(fieldName);
    }
  }

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throwRequiredField(fieldName);
    }

    return value;
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) {
      throwRequiredField(fieldName);
    }

    return value;
  }

  public static long requirePositive(String fieldName, long value) {
    if (value <= 0) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          "%s는(은) 0보다 커야 합니다.".formatted(fieldName)
      );
    }

    return value;
  }

  public static BigDecimal requirePositivePrice(String fieldName, BigDecimal price) {
    if (price == null) {
      throwRequiredField(fieldName);
    }

    if (price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_PRODUCT_PRICE);
    }

    return price;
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

    if ("status".equals(fieldName) || "currentStatus".equals(fieldName)) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_STATUS_REQUIRED);
    }

    throwRequiredField(fieldName);
    return null;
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

  public static String resolveSort(String value) {
    String normalized = normalize(value);
    if (normalized == null) {
      return DEFAULT_SORT;
    }

    String sort = normalized.toUpperCase();

    if (!isAllowedSort(sort)) {
      throw new ProductCustomException(ProductExceptionCode.UNSUPPORTED_PRODUCT_SORT);
    }

    return sort;
  }

  public static Integer resolveLimit(String value) {
    if (value == null || value.isBlank()) {
      return DEFAULT_LIMIT;
    }

    try {
      int limit = Integer.parseInt(value.trim());

      if (limit <= 0) {
        throw new ProductCustomException(ProductExceptionCode.INVALID_PRODUCT_LIMIT);
      }

      return limit;
    } catch (NumberFormatException e) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_PRODUCT_LIMIT);
    }
  }

  public static BigDecimal parseBigDecimal(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      return null;
    }

    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_PRODUCT_PRICE_FORMAT,
          "%s는(은) 숫자 형식이어야 합니다.".formatted(fieldName)
      );
    }
  }

  public static List<String> parseTags(String value) {
    if (value == null || value.isBlank()) {
      return List.of();
    }

    List<String> tags = Arrays.stream(value.split(","))
        .map(String::trim)
        .filter(tag -> !tag.isBlank())
        .distinct()
        .toList();

    validateTagSize(tags);
    return tags;
  }

  public static void validateTagSize(List<String> tags) {
    if (tags == null || tags.isEmpty()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_PRODUCT_TAG);
    }

    if (tags.size() > 3) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_TAG_LIMIT_EXCEEDED);
    }
  }

  public static void validateCoverImageRule(
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String coverImageKey
  ) {
    boolean hasAnyImages = !isEmpty(imageKeyList) || !isEmpty(images);
    if (!hasAnyImages) {
      return;
    }

    if (coverImageKey == null || coverImageKey.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_COVER_IMAGE_KEY);
    }

    if (!imageKeyList.isEmpty() && !imageKeyList.contains(coverImageKey)) {
      throw new ProductCustomException(ProductExceptionCode.COVER_IMAGE_NOT_FOUND);
    }
  }

  public static void compareToZero(BigDecimal price) {
    requirePositivePrice("price", price);
  }

  public static boolean nonBlank(String value) {
    return value != null && !value.isBlank();
  }

  public static boolean isEmpty(List<?> values) {
    return values == null || values.isEmpty();
  }

  public static <T> T coalesce(T first, T second) {
    return first != null ? first : second;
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

  private static void throwRequiredField(String fieldName) {
    throw new ProductCustomException(
        ProductExceptionCode.REQUIRED_FIELDS,
        "%s는(은) 필수 입력값입니다.".formatted(fieldName)
    );
  }
}