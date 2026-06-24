package com.memecommerce.emoji.infra.ddb.converter;

import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class EmojiPackStatusConverter implements AttributeConverter<EmojiPackStatus> {

  @Override
  public AttributeValue transformFrom(EmojiPackStatus input) {
    String s = (input == null ? EmojiPackStatus.REVIEW_PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public EmojiPackStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return EmojiPackStatus.REVIEW_PENDING;
    return EmojiPackStatus.from(av.s());
  }

  @Override
  public EnhancedType<EmojiPackStatus> type() {
    return EnhancedType.of(EmojiPackStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
