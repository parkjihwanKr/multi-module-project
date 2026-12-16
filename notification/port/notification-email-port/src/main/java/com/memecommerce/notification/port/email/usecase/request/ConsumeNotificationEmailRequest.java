package com.memecommerce.notification.port.email.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ConsumeNotificationEmailRequest {
  private final String notificationId;
  private ConsumeNotificationEmailRequest(String notificationId) {
    this.notificationId = ValidationAssert.requireNonBlank("notificationId", notificationId);
  }
  public static ConsumeNotificationEmailRequest of(String notificationId) {
    return new ConsumeNotificationEmailRequest(notificationId);
  }
}

