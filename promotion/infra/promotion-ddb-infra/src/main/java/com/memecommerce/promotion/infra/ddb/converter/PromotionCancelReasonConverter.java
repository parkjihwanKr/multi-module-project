package com.memecommerce.promotion.infra.ddb.converter;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PromotionCancelReasonConverter implements AttributeConverter<PromotionCancelReason> {
  @Override
  public AttributeValue transformFrom(PromotionCancelReason input) {
    if (input == null) return AttributeValue.fromNul(true);
    return AttributeValue.fromS(input.getCode());
  }

  @Override
  public PromotionCancelReason transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return null;
    return PromotionCancelReason.from(av.s());
  }

  @Override
  public EnhancedType<PromotionCancelReason> type() {
    return EnhancedType.of(PromotionCancelReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
