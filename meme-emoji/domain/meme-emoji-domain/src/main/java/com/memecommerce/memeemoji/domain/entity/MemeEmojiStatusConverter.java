package com.memecommerce.memeemoji.domain.entity;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiStatusConverter implements AttributeConverter<MemeEmojiStatus> {

  @Override
  public AttributeValue transformFrom(MemeEmojiStatus input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeEmojiStatus transformTo(AttributeValue input) {
    if (input == null) {
      return null;
    }

    if (Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return MemeEmojiStatus.fromCode(input.s());
  }

  @Override
  public EnhancedType<MemeEmojiStatus> type() {
    return EnhancedType.of(MemeEmojiStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}