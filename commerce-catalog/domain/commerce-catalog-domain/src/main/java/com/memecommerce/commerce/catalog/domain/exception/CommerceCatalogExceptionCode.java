package com.memecommerce.commerce.catalog.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CommerceCatalogExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "COMMERCE-CATALOG-001",
      "Commerce Catalog를 찾을 수 없습니다."
  ),

  ALREADY_EXISTS(
      DomainHttpStatus.CONFLICT.getValue(),
      "COMMERCE-CATALOG-002",
      "이미 생성된 Commerce Catalog입니다."
  ),

  REQUIRED_DDB_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-003",
      "Commerce Catalog DynamoDB 테이블 이름은 필수입니다."
  ),

  NOT_CONNECT_DDB_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-004",
      "Commerce Catalog DynamoDB에 연결할 수 없습니다."
  ),

  DDB_OPERATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-005",
      "Commerce Catalog DynamoDB 처리에 실패했습니다."
  ),

  REQUIRED_COMMAND(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-006",
      "Commerce Catalog Command는 필수입니다."
  ),

  REQUIRED_SUMMARY_QUERY(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-007",
      "Commerce Catalog 요약 조회 요청은 필수입니다."
  ),

  REQUIRED_EMOJI_ITEM_SUMMARY_QUERY(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-008",
      "이모지 아이템 요약 조회 요청은 필수입니다."
  ),

  REQUIRED_USER_SUB(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-009",
      "사용자 식별자는 필수입니다."
  ),

  INVALID_EMOJI_ITEM_CATALOG_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-010",
      "나의 이모지 아이템 조회는 EMOJI_ITEM 타입만 허용합니다."
  ),

  REQUIRED_PROJECT_COMMAND(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-011",
      "Commerce Catalog Projection Command는 필수입니다."
  ),

  REQUIRED_CATALOG_PAYLOAD(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-012",
      "Commerce Catalog Outbox Payload는 필수입니다."
  ),

  SOURCE_ID_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-013",
      "Outbox sourceId와 Payload id가 일치하지 않습니다."
  ),

  UNSUPPORTED_EVENT_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-014",
      "지원하지 않는 Commerce Catalog 이벤트 유형입니다."
  ),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-015",
      "카탈로그 필수 필드가 필요합니다 : "
  ),

  SEARCH_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-016",
      "상품 검색을 처리하지 못했습니다."
  ),

  REQUIRED_OBJECTS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-017",
      "해당 하는 객체가 필요합니다 : "
  ),

  UNSUPPORTED_SEARCH_PROVIDER(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMERCE-CATALOG-018",
      "지원하지 않는 Commerce Catalog 검색 provider입니다."
  ),
  ADMIN_REQUIRED(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMERCE-CATALOG-019",
      "관리자 권한이 필요합니다."),
  DDB_PERMANENT_FAILURE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-020",
      "Commerce Catalog 저장소 설정 또는 접근 권한을 확인해야 합니다."),
  INVALID_STORED_CATALOG(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "COMMERCE-CATALOG-021",
      "저장된 Commerce Catalog 데이터가 올바르지 않습니다."),
  ;

  private final int status;
  private final String code;
  private final String message;
}