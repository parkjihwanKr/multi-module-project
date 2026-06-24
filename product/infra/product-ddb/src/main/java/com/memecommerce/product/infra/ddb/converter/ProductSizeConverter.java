package com.memecommerce.product.infra.ddb.converter;

import com.memecommerce.product.domain.entity.ProductSize;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductSizeConverter implements AttributeConverter<ProductSize> {
  @Override
  public AttributeValue transformFrom(ProductSize input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.fromS(input.getCode());
  }

  @Override
  public ProductSize transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      return null;
    }
    return ProductSize.from(av.s());
  }

  @Override
  public EnhancedType<ProductSize> type() {
    return EnhancedType.of(ProductSize.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}

