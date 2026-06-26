package com.memecommerce.file.infra.outbox.converter;

import com.memecommerce.file.infra.outbox.entity.FileOutboxReason;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * DynamoDB Enhanced Client converter for FileOutboxReason.
 * Stored as DynamoDB String (S).
 */
public final class FileOutboxReasonConverter implements AttributeConverter<FileOutboxReason> {

  @Override
  public AttributeValue transformFrom(FileOutboxReason input) {
    if (input == null) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.builder().s(input.name()).build();
  }

  @Override
  public FileOutboxReason transformTo(AttributeValue input) {
    if (input == null) return null;
    if (Boolean.TRUE.equals(input.nul())) return null;

    String s = input.s();
    if (s == null || s.isBlank()) return null;

    try {
      return FileOutboxReason.valueOf(s);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  @Override
  public EnhancedType<FileOutboxReason> type() {
    return EnhancedType.of(FileOutboxReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
