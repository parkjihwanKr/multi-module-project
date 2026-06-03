package com.memecommerce.product.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ProductExceptionCode {

  // message : null -> customExceptionMessage 필요
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND,
      "PRODUCT-001",
      "해당 상품을 찾을 수 없습니다."
  ),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-002",
      null
  ),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-003",
      null
  ),
  NOT_MATCH_ON_SALE_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-004",
      "현재 상품은 판매 중이지 않습니다."
  ),
  INSUFFICIENT_STOCK(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-005",
      "현재 상품의 재고량보다 더 많이 요청하였습니다."
  ),
  DUPLICATE_NAME(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-006",
      "중복되는 상품명이 존재합니다."
  ),
  NOT_MATCH_OWNER(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-007",
      "해당 상품의 주인과 로그인한 사람은 일치하지 않습니다."
  ),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "PRODUCT-008",
      "해당 상품의 테이블 이름이 등록되지 않았습니다."
  ),
  REQUIRED_DDB_CLIENT(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "PRODUCT-009",
      "해당 상품의 DDB 클라이언트와 연결되지 않았습니다."
  ),
  NOT_ALLOW_UPDATE_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-010",
      "해당 상품은 수정할 수 없는 상태입니다."
  ),
  UNSUPPORTED_PRODUCT_TAG(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-011",
      "지원하지 않는 상품 태그입니다."
  ),
  PRODUCT_IS_NOT_DELETED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-012",
      "상품이 삭제된 상태가 아닙니다."
  ),
  PRODUCT_IS_DELETED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-013",
      "이미 삭제된 상품입니다."
  ),

  PRODUCT_DELETE_REQUEST_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-014",
      "상품 삭제/복원 요청 정보가 필요합니다."
  ),
  PRODUCT_DELETE_CALLER_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-015",
      "상품 삭제/복원 요청자 정보가 필요합니다."
  ),
  PRODUCT_DELETE_TARGET_REQUIRED(
      HttpStatusCode.NOT_FOUND,
      "PRODUCT-016",
      "삭제/복원할 상품 정보를 찾을 수 없습니다."
  ),
  PRODUCT_DELETE_TIME_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-017",
      "상품 삭제/복원 요청 시간이 필요합니다."
  ),
  PRODUCT_OWNER_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-018",
      "상품 소유자 정보가 필요합니다."
  ),
  PRODUCT_CALLER_SUB_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-019",
      "요청자 식별 정보가 필요합니다."
  ),
  PRODUCT_ROLE_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-020",
      "현재 역할로는 상품 삭제/복원을 요청할 수 없습니다."
  ),
  PRODUCT_DELETE_TOO_FAST(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-021",
      "상품 상태 변경 직후에는 삭제/복원을 다시 요청할 수 없습니다."
  ),
  PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-022",
      "현재 상품 상태에서는 삭제할 수 없습니다."
  ),
  PRODUCT_RESTORE_NOT_ALLOWED_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-023",
      "현재 상품 상태에서는 복원할 수 없습니다."
  ),
  PRODUCT_RESTORE_PREVIOUS_STATUS_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-024",
      "상품을 복원하기 위한 이전 상태 정보가 필요합니다."
  ),
  PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-025",
      "상품을 복원할 수 없는 이전 상태입니다."
  ),
  PRODUCT_VERSION_CONFLICT(
      409,
      "PRODUCT-026",
      "상품 정보가 이미 변경되었습니다. 다시 조회 후 요청해주세요."
  ),
  PRODUCT_CONDITION_CHECK_FAILED(
      409,
      "PRODUCT-027",
      "상품 상태 변경 조건을 만족하지 않습니다."
  ),
  PRODUCT_STATUS_CREATED_AT_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-028",
      "상품 상태 정렬키 정보가 필요합니다."
  ),
  UNSUPPORTED_PRODUCT_SEARCH_PROVIDER(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-029",
      "지원하지 않는 상품 검색 Provider입니다."
  ),
  REQUIRED_OBJECTS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-030", null
  ),
  PRODUCT_SEARCH_FAILED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-031", null
  ),
  CREATE_PRODUCT_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-032", "상품을 생성할 권한이 없습니다."
  ),
  PATCH_PRODUCT_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-033", "상품을 수정할 권한이 없습니다."
  ),
  GET_DELETED_PRODUCTS_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-034", "상품을 조회/삭제할 권한이 없습니다."
  ),
  GET_PRODUCTS_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-034", "상품을 조회할 권한이 없습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}