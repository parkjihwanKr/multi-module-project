package com.memecommerce.platform.aws.ddb.converter;

import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class InstantEpochMillisConverter
    implements AttributeConverter<Instant> {
  @Override public AttributeValue transformFrom(Instant input) {
    if (input == null) return AttributeValue.builder().nul(true).build();
    return AttributeValue.builder().n(Long.toString(input.toEpochMilli())).build();
  }
  @Override public Instant transformTo(AttributeValue av) {
    if (av == null || av.n() == null || av.n().isBlank()) return null;
    return Instant.ofEpochMilli(Long.parseLong(av.n()));
  }

  @Override
  public EnhancedType<Instant> type() {
    return null;
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.N;
  }
}

