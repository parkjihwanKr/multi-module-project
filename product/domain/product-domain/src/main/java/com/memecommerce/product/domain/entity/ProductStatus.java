package com.memecommerce.product.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Locale;
import java.util.Set;

public enum ProductStatus {
  // 판매 중
  ACTIVE("ACTIVE"),
  ON_SALE("ON_SALE"),
  SALE_ENDED("SALE_ENDED"),
  TEMPORARILY_SOLD_OUT("TEMPORARILY_SOLD_OUT"),
  SOLD_OUT("SOLD_OUT"),
  // 심사/검수 대기, 노출 불가, 판매자 자신한테만 보이는 페이지에서만 노출
  REVIEW_PENDING("REVIEW_PENDING"),
  // 반려됨(노출 불가)
  REJECTED("REJECTED"),
  // 판매 예정(사전 공개/오픈 전), 보이지만 필터링
  COMING_SOON("COMING_SOON"),
  DELETED("DELETED");

  private final String code;

  ProductStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  /** 문자열 → Enum 안전 변환(과거/대소문자/별칭 대응) */
  @JsonCreator
  public static ProductStatus from(String v) {
    if (v == null) return REVIEW_PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    // 정식 코드와 일치하면 바로 반환
    for (ProductStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("ONSALE".equals(s)) return ON_SALE;
    if ("PENDING_REVIEW".equals(s)) return REVIEW_PENDING;
    if ("COMINGSOON".equals(s)) return COMING_SOON;

    // 알 수 없는 값은 검수 대기로 폴백
    return REVIEW_PENDING;
  }

  /** 상태 전이 규칙 (상품 도메인 전용) */
  public boolean canTransitTo(ProductStatus target) {
    return switch (this) {
        // 검수 대기 → 판매중 / 반려 / 판매예정
      case REVIEW_PENDING, ACTIVE ->
          target == ON_SALE || target == REJECTED || target == COMING_SOON || target == DELETED;
        // 판매 예정 → 판매중 / 반려
      case COMING_SOON -> target == ON_SALE || target == REJECTED;
        // 판매 중 → 검수 대기(수정/재검), 반려(운영 중단)
      case ON_SALE ->
          target == TEMPORARILY_SOLD_OUT
              || target == SOLD_OUT
              || target == SALE_ENDED
              || target == REVIEW_PENDING
              || target == REJECTED
              || target == DELETED;
      case SALE_ENDED -> target == REVIEW_PENDING || target == DELETED;
      case TEMPORARILY_SOLD_OUT ->
          target == ON_SALE
              || target == SOLD_OUT
              || target == SALE_ENDED
              || target == REVIEW_PENDING
              || target == DELETED;
      case SOLD_OUT ->
          target == SOLD_OUT || target == ON_SALE || target == SALE_ENDED || target == DELETED;
        // 반려는 종단 상태
      case REJECTED -> target == DELETED;
      case DELETED -> false;
    };
  }

  public boolean isPublicVisible() {
    return this == ON_SALE || this == COMING_SOON || this == TEMPORARILY_SOLD_OUT;
  }

  public static void isOnSale(ProductStatus currentStatus) {
    if (!ON_SALE.equals(currentStatus))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
  }

  public static boolean isAvailableRestore(ProductStatus previousStatus) {
    // 1) 삭제된 상태 확인
    if (!previousStatus.equals(DELETED))
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_NOT_DELETED);

    // 2) 복원할 수 있는지 확인
    Set<ProductStatus> availableSet = Set.of(ACTIVE, ON_SALE);
    for (ProductStatus status : availableSet) {
      if (previousStatus.equals(status)) return true;
    }
    return false;
  }

  public static boolean isAvailableDelete(ProductStatus requestStatus) {
    // 1) 삭제된 상태 확인
    if (requestStatus.equals(DELETED))
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_DELETED);

    // 2) 삭제 할 수 있는지 확인 - REVIEW_PENDING 추가
    Set<ProductStatus> availableSet = Set.of(REVIEW_PENDING, ACTIVE, ON_SALE);
    for (ProductStatus status : availableSet) {
      if (requestStatus.equals(status)) return true;
    }
    return false;
  }
}
