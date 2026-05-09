package com.memecommerce.session.domain.entity;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class SessionTypeConverter implements AttributeConverter<SessionType> {
  @Override
  public AttributeValue transformFrom(SessionType r) {
    return AttributeValue.fromS(r == null ? null : r.getCode());
  }
  @Override
  public SessionType transformTo(AttributeValue av) {
    String s = av.s();
    return s == null ? null : SessionType.fromCode(s);
  }
  @Override public EnhancedType<SessionType> type() { return EnhancedType.of(SessionType.class); }
  @Override public AttributeValueType attributeValueType() { return AttributeValueType.S; }
}
