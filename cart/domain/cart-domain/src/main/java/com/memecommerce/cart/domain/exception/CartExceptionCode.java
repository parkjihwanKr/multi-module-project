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
      HttpStatusCode.INTERNAL_SERVER_ERROR, "CART-002",
      "해당 장바구니가 DynamoDb와 연결되지 않았습니다."),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "CART-003",
      "해당 장바구니 테이블이 구성되지 않았습니다."),
  REQUIRED_FIELD(
      HttpStatusCode.BAD_REQUEST, "CART-004",
      "특정 필드가 누락되었습니다."),
  CONFLICT(
      409, "CART-005",
      "해당 장바구니 API 요청 도중, 동시 요청 건이 많아 충돌하였습니다."),
  NOT_EXIST_TARGET_SNAPSHOT(
      HttpStatusCode.NOT_FOUND, "CART-006",
      "장바구니에 등록할 상품/이모지/밈모지가 존재하지 않습니다."),
  NOT_EXIST_VALIDATE_FILE(
      HttpStatusCode.BAD_REQUEST, "CART-007",
      "검증을 해야할 파일들 중 하나 이상이 없습니다."),
  DDB_ERROR(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "CART-008",
      "장바구니 데이터 처리 중 오류가 발생했습니다."),
  PATCH_CART_ITEM_QUANTITY_SAME_AS_CURRENT(
      HttpStatusCode.BAD_REQUEST, "CART-009",
      "현재 장바구니에 담긴 수량과 요청하신 상품의 수량이 같습니다."),
  CART_ITEM_OWNER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "CART-010",
      "현재 장바구니의 소유자가 아닙니다."),
  REQUIRED_DELETE_ITEM_IDS(
      HttpStatusCode.BAD_REQUEST, "CART-011",
      "삭제할 아이템 아이디를 요청 받지 못했습니다."),
  DELETE_ITEM_REQUEST_SIZE_MAX(
      HttpStatusCode.BAD_REQUEST, "CART-012",
      "한 요청에 삭제할 수 있는 장바구니의 갯수는 20개가 최대입니다."),
  REQUIRED_CART_ITEM_TYPE(
      HttpStatusCode.BAD_REQUEST, "CART-013",
      "장바구니 항목 타입은 필수입니다."),
  UNSUPPORTED_CART_ITEM_TYPE(
      HttpStatusCode.BAD_REQUEST, "CART-014",
      "지원하지 않는 장바구니 항목 타입입니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}