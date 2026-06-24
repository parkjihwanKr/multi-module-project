package com.memecommerce.product.infra.ddb.converter;

import com.memecommerce.product.domain.entity.ProductCategory;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductCategoryConverter implements AttributeConverter<ProductCategory> {
  @Override
  public AttributeValue transformFrom(ProductCategory input) {
    return input == null
        ? AttributeValue.builder().nul(true).build()
        : AttributeValue.fromS(input.getCode());
  }

  @Override
  public ProductCategory transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      return null;
    }
    return ProductCategory.from(av.s());
  }

  @Override
  public EnhancedType<ProductCategory> type() {
    return EnhancedType.of(ProductCategory.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
