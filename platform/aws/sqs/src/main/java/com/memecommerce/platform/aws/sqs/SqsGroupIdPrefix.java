package com.memecommerce.platform.aws.sqs;

public enum SqsGroupIdPrefix {
  PRODUCT_DRAFT_CREATED("product-draft-created"),
  PRODUCT_OUTBOX("product-outbox");

  private final String value;

  SqsGroupIdPrefix(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("value must not be blank");
    }
    this.value = value;
  }

  public String getValue() {
    return value;
  }
}
