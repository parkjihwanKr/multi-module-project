package com.memecommerce.user.infra.ddb.converter;

import com.memecommerce.user.domain.entity.Gender;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class GenderCodeConverter implements AttributeConverter<Gender> {
  @Override
  public AttributeValue transformFrom(Gender gender) {
    return AttributeValue.fromS(gender == null ? null : gender.getCode());
  }

  @Override
  public Gender transformTo(AttributeValue attributeValue) {
    return attributeValue == null ? null : Gender.fromCode(attributeValue.s());
  }

  @Override
  public EnhancedType<Gender> type() {
    return EnhancedType.of(Gender.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
