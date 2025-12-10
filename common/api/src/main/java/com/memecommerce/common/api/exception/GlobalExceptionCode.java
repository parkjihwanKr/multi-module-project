package com.memecommerce.common.api.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum GlobalExceptionCode {
  // Cognito
  NOT_EXIST_SUB_DATA
      (HttpStatusCode.FORBIDDEN, "COGNITO-001", "일치하는 sub 데이터가 없습니다."),

  // SQS
  FAIL_PUBLISH_SQS(
      HttpStatusCode.BAD_REQUEST, "SQS-001", "SQS 큐에 publish 실패"),
  SQS_JSON_PARSE_ERROR(
      HttpStatusCode.BAD_REQUEST, "SQS-002", "SQS 큐 Json parser 에러"),

  VALIDATION_ERROR(
      HttpStatusCode.BAD_REQUEST, "VALID", null),
  NOT_EXIST_DOMAIN_TYPE(
      HttpStatusCode.BAD_REQUEST, "VALID-DOMAIN-TYPE-001", "존재하지 않는 도메인 형식입니다."),
  NOT_ALLOWED_HTTP_METHOD(
      HttpStatusCode.METHOD_NOT_ALLOWED, "HTTPS-METHOD-001", "허용하지 않는 http method입니다."),
  SERVER_ERROR
      (HttpStatusCode.INTERNAL_SERVER_ERROR, "SERVER-001", "일치하는 sub 데이터가 없습니다.")
  ,;
  private final int httpStatus;
  private final String errorCode;
  private final String message;

}
