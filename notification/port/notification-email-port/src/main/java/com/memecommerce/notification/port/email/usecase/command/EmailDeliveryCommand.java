package com.memecommerce.notification.port.email.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Getter;

@Getter
public final class EmailDeliveryCommand {
  private final String notificationId;
  private final String scheduleName;
  private final Instant sendAt;
  private final String fromAddress;
  private final String toAddress;
  private final String subject;
  private final String textBody;
  private final boolean scheduled;

  private EmailDeliveryCommand(String id, String name, Instant sendAt, String from, String to,
      String subject, String body, boolean scheduled) {
    this.notificationId = ValidationAssert.requireNonBlank("notificationId", id);
    this.scheduleName = ValidationAssert.requireNonBlank("scheduleName", name);
    this.sendAt = ValidationAssert.requireNonNull("sendAt", sendAt);
    this.fromAddress = ValidationAssert.requireNonBlank("fromAddress", from);
    this.toAddress = ValidationAssert.requireNonBlank("toAddress", to);
    this.subject = ValidationAssert.requireNonBlank("subject", subject);
    this.textBody = ValidationAssert.requireNonBlank("textBody", body);
    this.scheduled = scheduled;
  }
  public static EmailDeliveryCommand of(String id, String name, Instant sendAt, String from,
      String to, String subject, String body, boolean scheduled) {
    return new EmailDeliveryCommand(id, name, sendAt, from, to, subject, body, scheduled);
  }
}

