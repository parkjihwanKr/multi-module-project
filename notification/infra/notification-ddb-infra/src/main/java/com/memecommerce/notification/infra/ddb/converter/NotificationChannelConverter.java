package com.memecommerce.notification.infra.ddb.converter;

import com.memecommerce.notification.domain.entity.NotificationChannel;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class NotificationChannelConverter
    implements AttributeConverter<NotificationChannel> {

  @Override
  public AttributeValue transformFrom(NotificationChannel input) {
    if (input == null) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.builder().s(input.getValue()).build();
  }

  @Override
  public NotificationChannel transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul())) {
      return null;
    }
    return NotificationChannel.from(input.s());
  }

  @Override
  public EnhancedType<NotificationChannel> type() {
    return EnhancedType.of(NotificationChannel.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
