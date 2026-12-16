package com.memecommerce.memeemoji.infra.ddb.mapper;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class MemeEmojiItemMapper {
  protected MemeEmojiItemMapper() {}

  public static AttributeValue stringAttr(String value){
    return AttributeValue.builder().s(value).build();
  }

  public static AttributeValue numberAttr(Number value){
    return AttributeValue.builder().n(String.valueOf(value)).build();
  }

  public static AttributeValue decimalAttr(BigDecimal value){
    return value == null ? nullAttr() : AttributeValue.builder().n(value.toPlainString()).build();
  }

  public static AttributeValue boolAttr(Boolean value){
    return value == null ? nullAttr() : AttributeValue.builder().bool(value).build();
  }

  public static AttributeValue instantAttr(Instant value){
    return AttributeValue.builder().s(value.toString()).build();
  }

  public static AttributeValue nullAttr(){
    return AttributeValue.builder().nul(true).build();
  }

  public static AttributeValue imageRefsAttr(List<MemeEmojiImageRef> refs) {
    if (refs == null || refs.isEmpty()) {
      return AttributeValue.builder().l(List.of()).build();
    }

    return AttributeValue.builder()
        .l(refs.stream().map(MemeEmojiItemMapper::imageRefAttr).toList())
        .build();
  }

  public static AttributeValue tagsAttr(List<CatalogTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return AttributeValue.builder().l(List.of()).build();
    }
    return AttributeValue.builder()
        .l(tags.stream()
            .map(tag -> stringAttr(tag.getCode()))
            .toList())
        .build();
  }

  private static AttributeValue imageRefAttr(MemeEmojiImageRef ref) {
    Map<String, AttributeValue> value = new LinkedHashMap<>();
    value.put("fileId", stringAttr(ref.getFileId()));
    value.put("bucket", stringAttr(ref.getBucket()));
    value.put("key", stringAttr(ref.getKey()));
    value.put("contentType", stringAttr(ref.getContentType()));
    value.put("size", ref.getSize() == null ? nullAttr() : numberAttr(ref.getSize()));
    value.put("primary", boolAttr(ref.isPrimary()));
    value.put("status", stringAttr(ref.getStatus().getCode()));
    value.put("rejectReason", ref.getRejectReason() == null ? nullAttr() : stringAttr(ref.getRejectReason()));
    value.put("createdAt", ref.getCreatedAt() == null ? nullAttr() : instantAttr(ref.getCreatedAt()));
    value.put("updatedAt", ref.getUpdatedAt() == null ? nullAttr() : instantAttr(ref.getUpdatedAt()));
    return AttributeValue.builder().m(value).build();
  }

  protected static String stringValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul()) || attributeValue.s() == null) {
      return null;
    }
    return attributeValue.s();
  }

  protected static Boolean boolValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.bool() == null) {
      return Boolean.FALSE;
    }
    return attributeValue.bool();
  }

  protected static Long longValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  protected static Integer intValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null) {
      return null;
    }
    return Integer.parseInt(attributeValue.n());
  }

  protected static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  protected static Instant instantValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.s() == null) {
      return null;
    }
    return Instant.parse(attributeValue.s());
  }

  protected static Boolean nullableBoolValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    return attributeValue.bool();
  }

  protected static Instant instantOrEpochMilliValue(
      Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    if (attributeValue.n() != null) {
      return Instant.ofEpochMilli(Long.parseLong(attributeValue.n()));
    }
    return attributeValue.s() == null ? null : Instant.parse(attributeValue.s());
  }

  protected static Instant nullableInstantValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    if (attributeValue.s() == null) {
      return null;
    }
    return Instant.parse(attributeValue.s());
  }

  protected static MemeEmojiPackStatus statusValue(
      Map<String, AttributeValue> item, String fieldName){
    String value = stringValue(item, fieldName);
    if (value == null) return null;
    return MemeEmojiPackStatus.valueOf(value);
  }

  protected static List<CatalogTag> tagsValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.l() == null || attributeValue.l().isEmpty()) {
      return List.of();
    }
    return CatalogTag.listOf(
        attributeValue.l().stream()
            .map(AttributeValue::s)
            .filter(value -> value != null && !value.isBlank())
            .toList());
  }

  protected static List<MemeEmojiImageRef> imageRefsValue(
      Map<String, AttributeValue> item,
      String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.l() == null || attributeValue.l().isEmpty()) {
      return List.of();
    }

    return attributeValue.l().stream()
        .map(AttributeValue::m)
        .filter(map -> map != null && !map.isEmpty())
        .map(MemeEmojiItemMapper::imageRefValue)
        .toList();
  }

  private static MemeEmojiImageRef imageRefValue(Map<String, AttributeValue> item) {
    return MemeEmojiImageRef.of(
        stringValue(item, "fileId"),
        stringValue(item, "bucket"),
        stringValue(item, "key"),
        stringValue(item, "contentType"),
        longValue(item, "size"),
        Boolean.TRUE.equals(boolValue(item, "primary")),
        MemeEmojiImageRefStatus.from(stringValue(item, "status")),
        stringValue(item, "rejectReason"),
        nullableInstantValue(item, "createdAt"),
        nullableInstantValue(item, "updatedAt"));
  }
}
