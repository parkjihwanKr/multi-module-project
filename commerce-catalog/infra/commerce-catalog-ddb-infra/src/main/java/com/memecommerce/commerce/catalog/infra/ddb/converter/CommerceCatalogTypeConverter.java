package com.memecommerce.commerce.catalog.infra.ddb.converter;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommerceCatalogTypeConverter implements AttributeConverter<CommerceCatalogType> {

  @Override
  public AttributeValue transformFrom(CommerceCatalogType input) {
    CommerceCatalogType value = input == null ? CommerceCatalogType.ALL : input;
    return AttributeValue.fromS(value.getCode());
  }

  @Override
  public CommerceCatalogType transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul()) || input.s() == null) {
      return CommerceCatalogType.ALL;
    }
    return CommerceCatalogType.fromCode(input.s());
  }

  @Override
  public EnhancedType<CommerceCatalogType> type() {
    return EnhancedType.of(CommerceCatalogType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
