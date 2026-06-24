package com.memecommerce.user.infra.ddb.mapper;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserDdbAttributeValues {
  private UserDdbAttributeValues() {}

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
  public static AttributeValue bool(boolean value) {
    return AttributeValue.fromBool(value);
  }
}
