package com.memecommerce.commerce.catalog.outbox.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CommerceCatalogOutboxExceptionCode {
  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "COMMERCE-CATALOG-OUTBOX-001",
      "카탈로그를 찾을 수 없습니다."),
  NOT_CONNECT_DDB_TABLE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "COMMERCE-CATALOG-OUTBOX-002",
      "COMMERCE-CATALOG-OUTBOX DDB Table과 연결되지 않았습니다."),
  REQUIRE_DDB_TABLE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "COMMERCE-CATALOG-OUTBOX-003",
      "COMMERCE-CATALOG-OUTBOX DDB Table 명과 일치하지 않습니다."),
  CONFLICT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "COMMERCE-CATALOG-OUTBOX-004",
      "COMMERCE-CATALOG-OUTBOX DDB Table 명과 일치하지 않습니다."
  ),
  REQUIRE_FILED(
      DomainHttpStatus.BAD_REQUEST.getValue(), "COMMERCE-CATALOG-OUTBOX-005",
      "해당 필드가 누락되었습니다."
  ),
  ;

  private final int status;
  private final String code;
  private final String message;

}
