package com.memecommerce.post.infra.ddb.converter;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PostAccessLevelConverter implements AttributeConverter<PostAccessLevel> {
  @Override
  public AttributeValue transformFrom(PostAccessLevel input) {
    String value = (input == null ? PostAccessLevel.PUBLIC : input).getCode();
    return AttributeValue.fromS(value);
  }

  @Override
  public PostAccessLevel transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      return PostAccessLevel.PUBLIC;
    }
    return PostAccessLevel.from(av.s());
  }

  @Override
  public EnhancedType<PostAccessLevel> type() {
    return EnhancedType.of(PostAccessLevel.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
