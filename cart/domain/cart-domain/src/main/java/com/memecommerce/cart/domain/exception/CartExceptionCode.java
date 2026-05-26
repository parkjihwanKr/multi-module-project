package com.memecommerce.cart.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum CartExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "CART-001",
      "해당 장바구니를 찾을 수 없습니다."),
  REQUIRED_DYNAMO_CLIENT(
      HttpStatusCode.BAD_REQUEST, "CART-002",
      "해당 장바구니가 DynamoDb와 연결되지 않았습니다."),
  REQUIRED_TABLE(
      HttpStatusCode.BAD_REQUEST, "CART-003",
      "해당 장바구니 테이블이 구성되지 않았습니다."),
  REQUIRED_FILED(
      HttpStatusCode.BAD_REQUEST, "CART-004",
      "특정 필드가 누락되었습니다."),
  CONFLICT(
      409, "CART-005",
      "해당 장바구니 API 요청 도중, 동시 요청 건이 많아 충돌하였습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
