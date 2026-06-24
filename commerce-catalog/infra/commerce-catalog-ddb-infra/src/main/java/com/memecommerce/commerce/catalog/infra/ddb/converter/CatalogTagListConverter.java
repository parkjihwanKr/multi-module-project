package com.memecommerce.commerce.catalog.infra.ddb.converter;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CatalogTagListConverter implements AttributeConverter<List<CatalogTag>> {

  @Override
  public AttributeValue transformFrom(List<CatalogTag> input) {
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
  public List<CatalogTag> transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul()) || input.l() == null) {
      return List.of();
    }

    return input.l().stream()
        .map(AttributeValue::s)
        .map(CatalogTag::fromCode)
        .toList();
  }

  @Override
  public EnhancedType<List<CatalogTag>> type() {
    return EnhancedType.listOf(CatalogTag.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.L;
  }
}
