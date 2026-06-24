package com.memecommerce.commerce.catalog.infra.ddb.converter;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommerceCatalogStatusConverter
    implements AttributeConverter<CommerceCatalogStatus> {

  @Override
  public AttributeValue transformFrom(CommerceCatalogStatus input) {
    if (input == null) {
      return AttributeValue.builder().nul(true).build();
    }

    return AttributeValue.builder()
        .s(input.getCode())
        .build();
  }

  @Override
  public CommerceCatalogStatus transformTo(AttributeValue input) {
    if (input == null || Boolean.TRUE.equals(input.nul()) || input.s() == null) {
      return null;
    }

    return CommerceCatalogStatus.fromCode(input.s());
  }

  @Override
  public EnhancedType<CommerceCatalogStatus> type() {
    return EnhancedType.of(CommerceCatalogStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}