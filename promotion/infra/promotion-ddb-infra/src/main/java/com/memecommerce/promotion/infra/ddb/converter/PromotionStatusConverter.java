package com.memecommerce.promotion.infra.ddb.converter;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PromotionStatusConverter implements AttributeConverter<PromotionStatus> {
  @Override
  public AttributeValue transformFrom(PromotionStatus input) {
    String s = (input == null ? PromotionStatus.DRAFT_SUBMITTED : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public PromotionStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return PromotionStatus.DRAFT_SUBMITTED;
    return PromotionStatus.from(av.s());
  }

  @Override
  public EnhancedType<PromotionStatus> type() {
    return EnhancedType.of(PromotionStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
