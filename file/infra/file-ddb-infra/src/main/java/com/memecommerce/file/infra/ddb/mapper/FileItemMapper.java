package com.memecommerce.file.infra.ddb.mapper;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class FileItemMapper {

  private FileItemMapper() {}

  public static Map<String, AttributeValue> toItem(UploadFile file) {
    Map<String, AttributeValue> item = new HashMap<>();

    putS(item, FileDdbSchema.FIELD_USER_SUB, file.getUserSub());
    putS(item, FileDdbSchema.FIELD_FILE_ID, file.getFileId());
    putS(item, FileDdbSchema.FIELD_PUB_ID, file.getPubId());
    if (file.getFileType() != null)
      putS(item, FileDdbSchema.FIELD_FILE_TYPE, file.getFileType().value());
    putS(item, FileDdbSchema.FIELD_BUCKET, file.getBucket());
    putS(item, FileDdbSchema.FIELD_KEY, file.getKey());
    putS(item, FileDdbSchema.FIELD_CONTENT_TYPE, file.getContentType());
    putN(item, FileDdbSchema.FIELD_SIZE, file.getSize());
    putInstant(item, FileDdbSchema.FIELD_CREATED_AT, file.getCreatedAt());
    putS(item, FileDdbSchema.FIELD_NICKNAME, file.getNickname());
    putS(item, FileDdbSchema.FIELD_PRODUCT_ID, file.getProductId());

    return item;
  }

  public static UploadFile toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String fileType = readS(item, FileDdbSchema.FIELD_FILE_TYPE);

    return UploadFile.builder()
        .userSub(readS(item, FileDdbSchema.FIELD_USER_SUB))
        .fileId(readS(item, FileDdbSchema.FIELD_FILE_ID))
        .pubId(readS(item, FileDdbSchema.FIELD_PUB_ID))
        .fileType(fileType == null ? null : FileType.from(fileType))
        .bucket(readS(item, FileDdbSchema.FIELD_BUCKET))
        .key(readS(item, FileDdbSchema.FIELD_KEY))
        .contentType(readS(item, FileDdbSchema.FIELD_CONTENT_TYPE))
        .size(readLong(item, FileDdbSchema.FIELD_SIZE))
        .createdAt(readInstant(item, FileDdbSchema.FIELD_CREATED_AT))
        .nickname(readS(item, FileDdbSchema.FIELD_NICKNAME))
        .productId(readS(item, FileDdbSchema.FIELD_PRODUCT_ID))
        .build();
  }

  public static Map<String, AttributeValue> pk(String userSub, String fileId) {
    return Map.of(
        FileDdbSchema.FIELD_USER_SUB, s(userSub),
        FileDdbSchema.FIELD_FILE_ID, s(fileId));
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static void putS(Map<String, AttributeValue> item, String name, String value) {
    if (value != null && !value.isBlank()) {
      item.put(name, AttributeValue.fromS(value));
    }
  }

  private static void putN(Map<String, AttributeValue> item, String name, Long value) {
    if (value != null) {
      item.put(name, AttributeValue.fromN(String.valueOf(value)));
    }
  }

  private static void putInstant(Map<String, AttributeValue> item, String name, Instant value) {
    if (value != null) {
      item.put(name, AttributeValue.fromN(String.valueOf(value.toEpochMilli())));
    }
  }

  private static String readS(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  private static Long readLong(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.valueOf(value.n());
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String name) {
    Long epochMillis = readLong(item, name);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
