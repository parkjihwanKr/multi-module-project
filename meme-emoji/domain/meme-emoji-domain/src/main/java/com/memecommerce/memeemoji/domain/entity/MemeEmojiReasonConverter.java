package com.memecommerce.memeemoji.domain.entity;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiReasonConverter implements AttributeConverter<MemeEmojiReason> {

  @Override
  public AttributeValue transformFrom(MemeEmojiReason input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeEmojiReason transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return MemeEmojiReason.fromCode(input.s());
  }

  @Override
  public EnhancedType<MemeEmojiReason> type() {
    return EnhancedType.of(MemeEmojiReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
