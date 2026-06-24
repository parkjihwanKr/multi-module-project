package com.memecommerce.memeemoji.infra.ddb.converter;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiImageRefStatusConverter
    implements AttributeConverter<MemeEmojiImageRefStatus> {

  @Override
  public AttributeValue transformFrom(MemeEmojiImageRefStatus input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.builder().s(input.getCode()).build();
  }

  @Override
  public MemeEmojiImageRefStatus transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul())) {
      return null;
    }

    return MemeEmojiImageRefStatus.from(input.s());
  }

  @Override
  public EnhancedType<MemeEmojiImageRefStatus> type() {
    return EnhancedType.of(MemeEmojiImageRefStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
