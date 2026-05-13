package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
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
    return AttributeValue.builder().bool(Boolean.TRUE.equals(value)).build();
  }

  public static AttributeValue instantAttr(Instant value){
    return AttributeValue.builder().s(value.toString()).build();
  }

  public static AttributeValue nullAttr(){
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
