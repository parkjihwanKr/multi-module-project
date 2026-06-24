package com.memecommerce.promotion.infra.ddb.converter;

import com.memecommerce.promotion.domain.entity.PromotionType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PromotionTypeConverter implements AttributeConverter<PromotionType> {
  @Override
  public AttributeValue transformFrom(PromotionType input) {
    String s = (input == null ? PromotionType.MAIN_BANNER : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public PromotionType transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return PromotionType.MAIN_BANNER;
    return PromotionType.from(av.s());
  }

  @Override
  public EnhancedType<PromotionType> type() {
    return EnhancedType.of(PromotionType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
