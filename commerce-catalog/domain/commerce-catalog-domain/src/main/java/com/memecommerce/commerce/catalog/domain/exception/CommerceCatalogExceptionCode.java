package com.memecommerce.commerce.catalog.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum CommerceCatalogExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND,
      "COMMERCE-CATALOG-001",
      "Commerce Catalog를 찾을 수 없습니다."
  ),

  ALREADY_EXISTS(
      409,
      "COMMERCE-CATALOG-002",
      "이미 생성된 Commerce Catalog입니다."
  ),

  REQUIRED_DDB_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "COMMERCE-CATALOG-003",
      "Commerce Catalog DynamoDB 테이블 이름은 필수입니다."
  ),

  NOT_CONNECT_DDB_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "COMMERCE-CATALOG-004",
      "Commerce Catalog DynamoDB에 연결할 수 없습니다."
  ),

  DDB_OPERATION_FAILED(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "COMMERCE-CATALOG-005",
      "Commerce Catalog DynamoDB 처리에 실패했습니다."
  ),

  REQUIRED_COMMAND(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-006",
      "Commerce Catalog Command는 필수입니다."
  ),

  REQUIRED_SUMMARY_QUERY(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-007",
      "Commerce Catalog 요약 조회 요청은 필수입니다."
  ),

  REQUIRED_EMOJI_ITEM_SUMMARY_QUERY(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-008",
      "이모지 아이템 요약 조회 요청은 필수입니다."
  ),

  REQUIRED_USER_SUB(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-009",
      "사용자 식별자는 필수입니다."
  ),

  INVALID_EMOJI_ITEM_CATALOG_TYPE(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-010",
      "나의 이모지 아이템 조회는 EMOJI_ITEM 타입만 허용합니다."
  ),

  REQUIRED_PROJECT_COMMAND(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-011",
      "Commerce Catalog Projection Command는 필수입니다."
  ),

  REQUIRED_CATALOG_PAYLOAD(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-012",
      "Commerce Catalog Outbox Payload는 필수입니다."
  ),

  SOURCE_ID_MISMATCH(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-013",
      "Outbox sourceId와 Payload id가 일치하지 않습니다."
  ),

  UNSUPPORTED_EVENT_TYPE(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-014",
      "지원하지 않는 Commerce Catalog 이벤트 유형입니다."
  ),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, 
      "COMMERCE-CATALOG-015",
      "카탈로그 필수 필드가 필요합니다 : "),
  SEARCH_FAILED(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-016", null
  ),
  REQUIRED_OBJECTS(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-017", "해당 하는 객체가 필요합니다 : "
  ),
  UNSUPPORTED_SEARCH_PROVIDER(
      HttpStatusCode.BAD_REQUEST,
      "COMMERCE-CATALOG-018",
      "지원하지 않는 Commerce Catalog 검색 provider입니다."
  ),
  ;

  private final int status;
  private final String code;
  private final String message;
}
