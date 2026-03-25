package com.memecommerce.emoji.domain.entity;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class EmojiStatusConverter implements AttributeConverter<EmojiStatus> {

  @Override
  public AttributeValue transformFrom(EmojiStatus input) {
    String s = (input == null ? EmojiStatus.PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public EmojiStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return EmojiStatus.PENDING;
    return EmojiStatus.from(av.s());
  }

  @Override
  public EnhancedType<EmojiStatus> type() {
    return EnhancedType.of(EmojiStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
