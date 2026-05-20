package com.memecommerce.file.infra.mapper;

import static com.memecommerce.file.infra.constants.FileDdbConstants.BUCKET;
import static com.memecommerce.file.infra.constants.FileDdbConstants.CONTENT_TYPE;
import static com.memecommerce.file.infra.constants.FileDdbConstants.CREATED_AT;
import static com.memecommerce.file.infra.constants.FileDdbConstants.DELETED_AT;
import static com.memecommerce.file.infra.constants.FileDdbConstants.FILE_TYPE;
import static com.memecommerce.file.infra.constants.FileDdbConstants.IS_DELETED;
import static com.memecommerce.file.infra.constants.FileDdbConstants.KEY;
import static com.memecommerce.file.infra.constants.FileDdbConstants.NICKNAME;
import static com.memecommerce.file.infra.constants.FileDdbConstants.PK;
import static com.memecommerce.file.infra.constants.FileDdbConstants.PRODUCT_ID;
import static com.memecommerce.file.infra.constants.FileDdbConstants.PUB_ID;
import static com.memecommerce.file.infra.constants.FileDdbConstants.SIZE;
import static com.memecommerce.file.infra.constants.FileDdbConstants.SK;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class FileItemMapper {
  private FileItemMapper(){}

  public static Map<String, AttributeValue> toItem(UploadFile file) {
    Map<String, AttributeValue> item = new HashMap<>();
    putS(item, PK, file.getUserSub());
    putS(item, SK, file.getFileId());
    putS(item, PUB_ID, file.getPubId());
    if (file.getFileType() != null) putS(item, FILE_TYPE, file.getFileType().value());
    putS(item, BUCKET, file.getBucket());
    putS(item, KEY, file.getKey());
    putS(item, CONTENT_TYPE, file.getContentType());
    putN(item, SIZE, file.getSize());
    putInstant(item, CREATED_AT, file.getCreatedAt());
    putS(item, NICKNAME, file.getNickname());
    if (file.getIsDeleted() != null) item.put(IS_DELETED, AttributeValue.fromBool(file.getIsDeleted()));
    putS(item, PRODUCT_ID, file.getProductId());
    putInstant(item, DELETED_AT, file.getDeletedAt());
    return item;
  }

  public static UploadFile toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;
    String fileType = readS(item, FILE_TYPE);
    return UploadFile.Builder.builder()
        .userSub(readS(item, PK))
        .fileId(readS(item, SK))
        .pubId(readS(item, PUB_ID))
        .fileType(fileType == null ? null : FileType.from(fileType))
        .bucket(readS(item, BUCKET))
        .key(readS(item, KEY))
        .contentType(readS(item, CONTENT_TYPE))
        .size(readLong(item, SIZE))
        .createdAt(readInstant(item, CREATED_AT))
        .nickname(readS(item, NICKNAME))
        .isDeleted(readBool(item, IS_DELETED))
        .productId(readS(item, PRODUCT_ID))
        .deletedAt(readInstant(item, DELETED_AT))
        .build();
  }

  public static Map<String, AttributeValue> pk(String pk, String sk) {
    return Map.of(PK, s(pk), SK, s(sk));
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static void putS(Map<String, AttributeValue> item, String name, String value) {
    if (value != null && !value.isBlank()) item.put(name, AttributeValue.fromS(value));
  }

  private static void putN(Map<String, AttributeValue> item, String name, Long value) {
    if (value != null) item.put(name, AttributeValue.fromN(String.valueOf(value)));
  }

  private static void putInstant(Map<String, AttributeValue> item, String name, Instant value) {
    if (value != null) item.put(name, AttributeValue.fromN(String.valueOf(value.toEpochMilli())));
  }

  private static String readS(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    if (value == null || value.s() == null || value.s().isBlank()) return null;
    return value.s();
  }

  private static Long readLong(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    if (value == null || value.n() == null || value.n().isBlank()) return null;
    return Long.valueOf(value.n());
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String name) {
    Long epochMillis = readLong(item, name);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  private static Boolean readBool(Map<String, AttributeValue> item, String name) {
    AttributeValue value = item.get(name);
    return value == null ? null : value.bool();
  }
}
