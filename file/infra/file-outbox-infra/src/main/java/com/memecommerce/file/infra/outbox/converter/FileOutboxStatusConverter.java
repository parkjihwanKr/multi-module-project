package com.memecommerce.file.infra.outbox.converter;

import com.memecommerce.file.infra.outbox.entity.FileOutboxStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * DynamoDB Enhanced Client converter for FileOutboxStatus.
 * Stored as DynamoDB String (S).
 */
public final class FileOutboxStatusConverter implements AttributeConverter<FileOutboxStatus> {

  @Override
  public AttributeValue transformFrom(FileOutboxStatus input) {
    if (input == null) {
      // Enhanced Client: null을 명시적으로 쓸 경우 NUL로 저장할 수 있음
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.builder().s(input.name()).build();
  }

  @Override
  public FileOutboxStatus transformTo(AttributeValue input) {
    if (input == null) return null;
    if (Boolean.TRUE.equals(input.nul())) return null;

    String s = input.s();
    if (s == null || s.isBlank()) return null;

    try {
      return FileOutboxStatus.valueOf(s);
    } catch (IllegalArgumentException e) {
      // 예전 데이터/오염 데이터 방어: 매핑 불가면 null 처리
      return null;
    }
  }

  @Override
  public EnhancedType<FileOutboxStatus> type() {
    return EnhancedType.of(FileOutboxStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
