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
      HttpStatusCode.BAD_REQUEST, "PRODUCT-005", "현재 상품의 재고량보다 더 많이 요청하였습니다."),
  DUPLICATE_NAME(
      HttpStatusCode.BAD_REQUEST, "PRODUCT-006",
      "중복되는 상품명이 존재합니다."),
  NOT_MATCH_OWNER(
      HttpStatusCode.BAD_REQUEST, "PRODUCT-007",
      "해당 상품의 주인과 로그인한 사람은 일치하지 않습니다."),
  REQUIRED_TABLE(
      HttpStatusCode.NOT_FOUND, "PRODUCT-008",
      "해당 상품의 테이블 이름이 등록되지 않았습니다."),
  REQUIRED_DDB_CLIENT(
      HttpStatusCode.NOT_FOUND, "PRODUCT-009",
      "해당 상품의 DDB 클라이언트와 연결되지 않았습니다."),
  NOT_ALLOW_UPDATE_STATUS(
      HttpStatusCode.NOT_FOUND, "PRODUCT-010",
      "해당 상품은 수정할 수 없는 상태입니다."
  ),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
