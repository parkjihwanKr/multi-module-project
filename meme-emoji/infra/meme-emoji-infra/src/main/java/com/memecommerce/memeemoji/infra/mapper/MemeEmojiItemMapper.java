package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class MemeEmojiItemMapper {
  protected MemeEmojiItemMapper() {}

  protected static AttributeValue stringAttr(String value){
    return AttributeValue.builder().s(value).build();
  }

  protected static AttributeValue numberAttr(Number value){
    return AttributeValue.builder().n(String.valueOf(value)).build();
  }

  protected static AttributeValue boolAttr(Boolean value){
    return AttributeValue.builder().bool(Boolean.TRUE.equals(value)).build();
  }

  protected static AttributeValue instantAttr(Instant value){
    return AttributeValue.builder().s(value.toString()).build();
  }

  protected static AttributeValue nullAttr(){
    return AttributeValue.builder().nul(true).build();
  }

  protected static String stringValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.s() == null) {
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

  protected static Instant instantValue(Map<String, AttributeValue> item, String fieldName){
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.s() == null) {
      return null;
    }
    return Instant.parse(attributeValue.s());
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

  protected static MemeEmojiStatus statusValue(
      Map<String, AttributeValue> item, String fieldName){
    String value = stringValue(item, fieldName);
    if (value == null) return null;
    return MemeEmojiStatus.valueOf(value);
  }
}