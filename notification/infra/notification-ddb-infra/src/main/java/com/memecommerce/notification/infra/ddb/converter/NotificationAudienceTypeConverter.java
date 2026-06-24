package com.memecommerce.notification.infra.ddb.converter;

import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class NotificationAudienceTypeConverter
    implements AttributeConverter<NotificationAudienceType> {

  @Override
  public AttributeValue transformFrom(NotificationAudienceType input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getValue()).build();
  }

  @Override
  public NotificationAudienceType transformTo(AttributeValue input) {
    if (input == null) {
      return null;
    }

    if (Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return NotificationAudienceType.from(input.s());
  }

  @Override
  public EnhancedType<NotificationAudienceType> type() {
    return EnhancedType.of(NotificationAudienceType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}