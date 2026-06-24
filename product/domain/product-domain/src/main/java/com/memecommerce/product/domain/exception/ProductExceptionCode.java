package com.memecommerce.product.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProductExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "PRODUCT-001",
      "해당 상품을 찾을 수 없습니다."
  ),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-002",
      null
  ),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-003",
      null
  ),

  NOT_MATCH_ON_SALE_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-004",
      "현재 상품은 판매 중 상태가 아닙니다."
  ),

  INSUFFICIENT_STOCK(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-005",
      "현재 상품의 재고보다 많은 수량을 요청할 수 없습니다."
  ),

  DUPLICATE_NAME(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-006",
      "중복되는 상품명이 존재합니다."
  ),

  NOT_MATCH_OWNER(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "PRODUCT-007",
      "해당 상품의 소유자와 로그인한 사용자가 일치하지 않습니다."
  ),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "PRODUCT-008",
      "상품 테이블 이름이 설정되지 않았습니다."
  ),

  REQUIRED_DDB_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "PRODUCT-009",
      "상품 DynamoDB 클라이언트가 연결되지 않았습니다."
  ),

  NOT_ALLOW_UPDATE_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-010",
      "해당 상품은 수정할 수 없는 상태입니다."
  ),

  UNSUPPORTED_PRODUCT_TAG(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-011",
      "지원하지 않는 상품 태그입니다."
  ),

  PRODUCT_IS_NOT_DELETED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-012",
      "상품이 삭제된 상태가 아닙니다."
  ),

  PRODUCT_IS_DELETED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-013",
      "이미 삭제된 상품입니다."
  ),

  PRODUCT_DELETE_REQUEST_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-014",
      "상품 삭제 또는 복원 요청 정보가 필요합니다."
  ),

  PRODUCT_DELETE_CALLER_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-015",
      "상품 삭제 또는 복원 요청자 정보가 필요합니다."
  ),

  PRODUCT_DELETE_TARGET_REQUIRED(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "PRODUCT-016",
      "삭제 또는 복원 대상 상품 정보를 찾을 수 없습니다."
  ),

  PRODUCT_DELETE_TIME_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-017",
      "상품 삭제 또는 복원 요청 시간이 필요합니다."
  ),

  PRODUCT_OWNER_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-018",
      "상품 소유자 정보가 필요합니다."
  ),

  PRODUCT_CALLER_SUB_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-019",
      "요청자 식별자 정보가 필요합니다."
  ),

  PRODUCT_ROLE_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "PRODUCT-020",
      "현재 역할로는 상품 삭제 또는 복원을 요청할 수 없습니다."
  ),

  PRODUCT_DELETE_TOO_FAST(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-021",
      "상품 상태 변경 직후에는 삭제 또는 복원을 다시 요청할 수 없습니다."
  ),

  PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-022",
      "현재 상품 상태에서는 삭제할 수 없습니다."
  ),

  PRODUCT_RESTORE_NOT_ALLOWED_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-023",
      "현재 상품 상태에서는 복원할 수 없습니다."
  ),

  PRODUCT_RESTORE_PREVIOUS_STATUS_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-024",
      "상품 복원을 위한 이전 상태 정보가 필요합니다."
  ),

  PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-025",
      "상품을 복원할 수 없는 이전 상태입니다."
  ),

  PRODUCT_VERSION_CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(),
      "PRODUCT-026",
      "상품 정보가 이미 변경되었습니다. 다시 조회한 뒤 요청해 주세요."
  ),

  PRODUCT_CONDITION_CHECK_FAILED(
      DomainHttpStatus.CONFLICT.getValue(),
      "PRODUCT-027",
      "상품 상태 변경 조건을 만족하지 않습니다."
  ),

  PRODUCT_STATUS_CREATED_AT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-028",
      "상품 상태 정렬을 위한 시간 정보가 필요합니다."
  ),

  REQUIRED_OBJECTS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-029",
      null
  ),

  CREATE_PRODUCT_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "PRODUCT-030",
      "상품을 생성할 권한이 없습니다."
  ),

  PATCH_PRODUCT_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "PRODUCT-031",
      "상품을 수정할 권한이 없습니다."
  ),

  REQUIRED_PRODUCT_SIZE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-032",
      "상품 사이즈는 필수 입력값입니다."
  ),

  UNSUPPORTED_PRODUCT_SIZE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-033",
      "지원하지 않는 상품 사이즈입니다."
  ),

  REQUIRED_PRODUCT_COLOR(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-034",
      "상품 색상은 필수 입력값입니다."
  ),

  UNSUPPORTED_PRODUCT_COLOR(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-035",
      "지원하지 않는 상품 색상입니다."
  ),

  REQUIRED_PRODUCT_TAG(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-036",
      "상품 태그는 최소 1개 이상 필요합니다."
  ),

  PRODUCT_TAG_LIMIT_EXCEEDED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-037",
      "상품 태그는 최대 3개까지만 선택할 수 있습니다."
  ),

  UNSUPPORTED_PRODUCT_SORT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-038",
      "지원하지 않는 상품 정렬 조건입니다."
  ),

  INVALID_PRODUCT_LIMIT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-039",
      "상품 조회 limit은 1 이상의 숫자여야 합니다."
  ),

  INVALID_PRODUCT_PRICE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-040",
      "상품 가격은 0보다 커야 합니다."
  ),

  INVALID_PRODUCT_PRICE_FORMAT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-041",
      "상품 가격은 숫자 형식이어야 합니다."
  ),

  PRODUCT_STATUS_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-042",
      "상품 상태 정보가 필요합니다."
  ),

  REQUIRED_COVER_IMAGE_KEY(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-043",
      "대표 이미지 키는 필수 입력값입니다."
  ),

  COVER_IMAGE_NOT_FOUND(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "PRODUCT-044",
      "대표 이미지 키가 상품 이미지 목록에 존재하지 않습니다."
  ),

  DDB_ERROR(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "PRODUCT-045",
      "상품 데이터 처리 중 오류가 발생했습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}