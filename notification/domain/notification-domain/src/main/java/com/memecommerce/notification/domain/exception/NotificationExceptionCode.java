package com.memecommerce.notification.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum NotificationExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "NOTIFICATION-001",
      "해당 알림을 찾을 수 없습니다."),

  INVALID_NOTIFICATION_AUDIENCE_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-002",
      "올바르지 않은 알림 대상 타입입니다."),

  INVALID_NOTIFICATION_SEVERITY(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-003",
      "올바르지 않은 알림 중요도입니다."),

  INVALID_NOTIFICATION_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-004",
      "올바르지 않은 알림 상태입니다."),

  INVALID_NOTIFICATION_CHANNEL(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-005",
      "올바르지 않은 알림 채널입니다."),

  NOT_CONNECT_DDB_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "NOTIFICATION-006",
      "알림 DynamoDB 테이블에 연결할 수 없습니다."),

  REQUIRE_DDB_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "NOTIFICATION-007",
      "알림 DynamoDB 테이블 이름은 필수입니다."),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-008",
      "해당 필드는 필수입니다 : "),

  MUST_BE_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "NOTIFICATION-009",
      "해당 값은 양수여야 합니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(),
      "NOTIFICATION-010",
      "버전 변경 중 DynamoDB 충돌이 발생했습니다."),
  ;

  private final int status;
  private final String code;
  private final String message;
}