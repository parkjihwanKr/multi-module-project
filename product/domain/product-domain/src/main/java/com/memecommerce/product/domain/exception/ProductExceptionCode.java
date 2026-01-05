package com.memecommerce.product.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ProductExceptionCode {
  // message : null -> customExceptionMessage 필요
  NOT_FOUND(
    HttpStatusCode.NOT_FOUND, "PRODUCT-001", "해당 상품을 찾을 수 없습니다."),
  REQUIRED_FIELDS(
    HttpStatusCode.NOT_FOUND, "PRODUCT-002", null),
  INVALID_ARGUMENT(
    HttpStatusCode.NOT_FOUND, "PRODUCT-003", null),
  NOT_MATCH_ON_SALE_STATUS(
      HttpStatusCode.NOT_FOUND, "PRODUCT-004", "현재 상품은 판매 중이지 않습니다."),
  INSUFFICIENT_STOCK(
      HttpStatusCode.BAD_REQUEST, "PRODUCT-005", "현재 상품의 재고량보다 더 많이 요청하였습니다."
  ),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
