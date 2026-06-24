package com.memecommerce.product.infra.ddb.converter;

import com.memecommerce.product.domain.entity.ProductStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductStatusConverter implements AttributeConverter<ProductStatus> {
  @Override
  public AttributeValue transformFrom(ProductStatus input) {
    String s = (input == null ? ProductStatus.REVIEW_PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public ProductStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return ProductStatus.REVIEW_PENDING;
    return ProductStatus.from(av.s());
  }

  @Override
  public EnhancedType<ProductStatus> type() {
    return EnhancedType.of(ProductStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
