package com.memecommerce.product.domain.entity;

import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class ProductTagListConverter implements AttributeConverter<List<ProductTag>> {

  @Override
  public AttributeValue transformFrom(List<ProductTag> input) {
    if (input == null) {
      return AttributeValue.builder().nul(true).build();
    }

    return AttributeValue.builder()
        .l(input.stream()
            .map(tag -> AttributeValue.builder().s(tag.getCode()).build())
            .toList())
        .build();
  }

  @Override
  public List<ProductTag> transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul()) || input.l() == null) {
      return List.of();
    }

    return input.l().stream()
        .map(AttributeValue::s)
        .map(ProductTag::fromCode)
        .toList();
  }

  @Override
  public EnhancedType<List<ProductTag>> type() {
    return EnhancedType.listOf(ProductTag.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.L;
  }
}