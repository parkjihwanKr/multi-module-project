package com.memecommerce.meme.infra.ddb.converter;

import com.memecommerce.meme.domain.entity.MemeStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeStatusConverter implements AttributeConverter<MemeStatus> {

  @Override
  public AttributeValue transformFrom(MemeStatus input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeStatus transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul())) {
      return null;
    }
    return MemeStatus.fromCode(input.s());
  }

  @Override
  public EnhancedType<MemeStatus> type() {
    return EnhancedType.of(MemeStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}