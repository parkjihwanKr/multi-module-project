package com.memecommerce.memeemoji.infra.validator;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiAttributeValidator {
  private MemeEmojiAttributeValidator(){}

  private AttributeValue stringAttr(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private AttributeValue boolAttr(boolean value) {
    return AttributeValue.builder().bool(value).build();
  }

  private AttributeValue nullAttr() {
    return AttributeValue.builder().nul(true).build();
  }

  private AttributeValue numberAttr(Number value) {
    return AttributeValue.builder().n(String.valueOf(value)).build();
  }
}
