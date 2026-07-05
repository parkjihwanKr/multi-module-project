package com.memecommerce.notification.infra.export.validator;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import java.time.Instant;

public class NotificationOutboundValidator {
  public void validateCreateOutbox(CreateNotificationOutboxCommand command, Instant now) {
    if (command == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "command");
    if (now == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "now");
    requireNonBlank("sourceDomain", command.getSourceDomain());
    requireNonBlank("sourceAggregateType", command.getSourceAggregateType());
    requireNonBlank("sourceAggregateId", command.getSourceAggregateId());
    requireNonBlank("eventType", command.getEventType());
    requireNonBlank("category", command.getCategory());
    requireNonBlank("targetKey", command.getTargetKey());
    requireNonBlank("idempotencyKey", command.getIdempotencyKey());
    if (command.getAudienceType() == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "audienceType");
    if (command.getSenderAudienceType() == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "senderAudienceType");
    if (command.getChannel() == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "channel");
    if (command.getSeverity() == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "severity");
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
