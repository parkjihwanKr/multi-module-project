package com.memecommerce.notifcation.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum NotificationExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "NOTIFICATION-001",
      "Notification not found."),
  INVALID_NOTIFICATION_AUDIENCE_TYPE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-002",
      "Invalid notification audience type."),
  INVALID_NOTIFICATION_SEVERITY(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-003",
      "Invalid notification severity."),
  INVALID_NOTIFICATION_STATUS(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-004",
      "부적절한 알림 상태입니다."),
  INVALID_NOTIFICATION_CHANNEL(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-005",
      "일치하지 않는 알림 채널입니다."),
  NOT_CONNECT_DDB_TABLE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-006",
      "Notification DDB Table과 연결되지 않았습니다."),
  REQUIRE_DDB_TABLE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-007",
      "Notification DDB Table 명과 일치하지 않습니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-008",
      "해당 필드가 필수적으로 필요합니다. : "),
  MUST_BE_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-009",
      "부적절한 알림 상태입니다."),
  CONFLICT(
      409, "NOTIFICATION-010",
      "ver 변경 중, DDB의 충돌 이슈가 발생하였습니다."),;

  private final int status;
  private final String code;
  private final String message;
}
