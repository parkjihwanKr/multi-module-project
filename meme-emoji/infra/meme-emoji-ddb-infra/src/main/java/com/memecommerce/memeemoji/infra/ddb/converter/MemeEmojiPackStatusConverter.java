package com.memecommerce.memeemoji.infra.ddb.converter;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiPackStatusConverter implements AttributeConverter<MemeEmojiPackStatus> {

  @Override
  public AttributeValue transformFrom(MemeEmojiPackStatus input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeEmojiPackStatus transformTo(AttributeValue input) {
    if (input == null) {
      return null;
    }

    if (Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return MemeEmojiPackStatus.fromCode(input.s());
  }

  @Override
  public EnhancedType<MemeEmojiPackStatus> type() {
    return EnhancedType.of(MemeEmojiPackStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}