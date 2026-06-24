package com.memecommerce.file.infra.ddb.converter;

import com.memecommerce.file.domain.entity.FileType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class FileTypeConverter implements AttributeConverter<FileType> {

  @Override
  public AttributeValue transformFrom(FileType input) {
    return input == null ? AttributeValue.fromNul(true) : AttributeValue.fromS(input.value());
  }

  @Override
  public FileType transformTo(AttributeValue input) {
    if (input == null) return null;
    if (Boolean.TRUE.equals(input.nul())) return null;
    return FileType.from(input.s());
  }

  @Override
  public EnhancedType<FileType> type() {
    return EnhancedType.of(FileType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
