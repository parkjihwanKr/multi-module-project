package com.memecommerce.post.infra.ddb.converter;

import com.memecommerce.post.domain.entity.PostStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PostStatusConverter implements AttributeConverter<PostStatus> {

  @Override
  public AttributeValue transformFrom(PostStatus input) {
    String value = (input == null ? PostStatus.PUBLISHED : input).getCode();
    return AttributeValue.fromS(value);
  }

  @Override
  public PostStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      return PostStatus.PUBLISHED;
    }
    return PostStatus.from(av.s());
  }

  @Override
  public EnhancedType<PostStatus> type() {
    return EnhancedType.of(PostStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
