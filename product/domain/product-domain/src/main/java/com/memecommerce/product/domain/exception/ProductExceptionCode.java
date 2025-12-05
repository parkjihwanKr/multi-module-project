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
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
