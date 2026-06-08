package com.memecommerce.commerce.catalog.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum CommerceCatalogExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "COMMERCE-CATALOG-001",
      "Catalogs not found."),
  NOT_CONNECT_DDB_TABLE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-002",
      "Notification DDB Table과 연결되지 않았습니다."),
  REQUIRE_DDB_TABLE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-003",
      "Notification DDB Table 명과 일치하지 않습니다."),
  CONFLICT(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-004",
      "Notification DDB Table 명과 일치하지 않습니다."
  ),
  ;

  private final int status;
  private final String code;
  private final String message;

}
