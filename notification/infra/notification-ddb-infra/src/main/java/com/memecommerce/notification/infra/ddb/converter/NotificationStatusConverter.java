package com.memecommerce.notification.infra.ddb.converter;

import com.memecommerce.notification.domain.entity.NotificationStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class NotificationStatusConverter
    implements AttributeConverter<NotificationStatus> {

  @Override
  public AttributeValue transformFrom(NotificationStatus input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getValue()).build();
  }

  @Override
  public NotificationStatus transformTo(AttributeValue input) {
    if (input == null) {
      return null;
    }

    if (Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return NotificationStatus.from(input.s());
  }

  @Override
  public EnhancedType<NotificationStatus> type() {
    return EnhancedType.of(NotificationStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}