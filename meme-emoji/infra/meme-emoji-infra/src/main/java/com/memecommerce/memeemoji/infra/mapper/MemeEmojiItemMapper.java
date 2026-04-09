package com.memecommerce.memeemoji.infra.mapper;

import java.time.Instant;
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
}