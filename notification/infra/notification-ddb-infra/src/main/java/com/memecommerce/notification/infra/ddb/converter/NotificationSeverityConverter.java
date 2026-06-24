package com.memecommerce.notification.infra.ddb.converter;

import com.memecommerce.notification.domain.entity.NotificationSeverity;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class NotificationSeverityConverter
    implements AttributeConverter<NotificationSeverity> {

  @Override
  public AttributeValue transformFrom(NotificationSeverity input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getValue()).build();
  }

  @Override
  public NotificationSeverity transformTo(AttributeValue input) {
    if (input == null) {
      return null;
    }

    if (Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return NotificationSeverity.from(input.s());
  }

  @Override
  public EnhancedType<NotificationSeverity> type() {
    return EnhancedType.of(NotificationSeverity.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}