package com.memecommerce.promotion.infra.ddb.converter;

import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PromotionTargetTypeConverter implements AttributeConverter<PromotionTargetType> {

  @Override
  public AttributeValue transformFrom(PromotionTargetType input) {
    PromotionTargetType targetType = input == null ? PromotionTargetType.PRODUCT : input;
    return AttributeValue.fromS(targetType.getCode());
  }

  @Override
  public PromotionTargetType transformTo(AttributeValue attributeValue) {
    if (attributeValue == null || attributeValue.s() == null) {
      return PromotionTargetType.PRODUCT;
    }
    return PromotionTargetType.from(attributeValue.s());
  }

  @Override
  public EnhancedType<PromotionTargetType> type() {
    return EnhancedType.of(PromotionTargetType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
