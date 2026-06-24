package com.memecommerce.product.infra.ddb.converter;

import com.memecommerce.product.domain.entity.ProductColor;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductColorConverter implements AttributeConverter<ProductColor> {
  @Override
  public AttributeValue transformFrom(ProductColor input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.fromS(input.getCode());
  }

  @Override
  public ProductColor transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      return null;
    }
    return ProductColor.from(av.s());
  }

  @Override
  public EnhancedType<ProductColor> type() {
    return EnhancedType.of(ProductColor.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
