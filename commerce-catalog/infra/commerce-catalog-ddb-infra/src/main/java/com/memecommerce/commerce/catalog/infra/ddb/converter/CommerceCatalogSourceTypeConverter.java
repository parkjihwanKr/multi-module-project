package com.memecommerce.commerce.catalog.infra.ddb.converter;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommerceCatalogSourceTypeConverter implements AttributeConverter<CommerceCatalogSourceType> {

  @Override
  public AttributeValue transformFrom(CommerceCatalogSourceType input) {
    if (input == null) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.fromS(input.getCode());
  }

  @Override
  public CommerceCatalogSourceType transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul()) || input.s() == null) {
      return null;
    }
    return CommerceCatalogSourceType.fromCode(input.s());
  }

  @Override
  public EnhancedType<CommerceCatalogSourceType> type() {
    return EnhancedType.of(CommerceCatalogSourceType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
