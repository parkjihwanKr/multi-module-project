package com.memecommerce.memeemoji.infra.ddb.converter;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiPackCancelReasonConverter implements AttributeConverter<MemeEmojiPackCancelReason> {

  @Override
  public AttributeValue transformFrom(MemeEmojiPackCancelReason input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeEmojiPackCancelReason transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return MemeEmojiPackCancelReason.fromCode(input.s());
  }

  @Override
  public EnhancedType<MemeEmojiPackCancelReason> type() {
    return EnhancedType.of(MemeEmojiPackCancelReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
