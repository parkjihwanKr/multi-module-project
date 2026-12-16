package com.memecommerce.notification.port.email.usecase.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import java.util.Optional;
import lombok.Getter;

@Getter
public final class EmailNotificationSnapshot {
  private final String notificationId;
  private final String recipient;
  private final String subject;
  private final String textBody;
  private final Optional<Instant> scheduledAt;

  private EmailNotificationSnapshot(String id, String recipient, String subject, String textBody,
      Optional<Instant> scheduledAt) {
    this.notificationId = ValidationAssert.requireNonBlank("notificationId", id);
    this.recipient = ValidationAssert.requireNonBlank("recipient", recipient);
    this.subject = ValidationAssert.requireNonBlank("subject", subject);
    this.textBody = ValidationAssert.requireNonBlank("textBody", textBody);
    this.scheduledAt = ValidationAssert.requireNonNull("scheduledAt", scheduledAt);
  }
  public static EmailNotificationSnapshot of(String id, String recipient, String subject,
      String textBody, Optional<Instant> scheduledAt) {
    return new EmailNotificationSnapshot(id, recipient, subject, textBody, scheduledAt);
  }
}

