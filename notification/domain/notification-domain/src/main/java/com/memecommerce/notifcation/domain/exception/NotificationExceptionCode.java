package com.memecommerce.notifcation.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum NotificationExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "NOTIFICATION-001",
      "해당 알림을 찾을 수 없습니다."),
  INVALID_NOTIFICATION_AUDIENCE_TYPE(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-002",
      "유효하지 않은 알림 대상 타입입니다."),
  INVALID_NOTIFICATION_SEVERITY(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-003",
      "유효하지 않은 알림 중요도입니다."),
  INVALID_NOTIFICATION_STATUS(
      HttpStatusCode.BAD_REQUEST, "NOTIFICATION-004",
      "유효하지 않은 알림 상태입니다."),

  ;

  private final int status;
  private final String code;
  private final String message;
}