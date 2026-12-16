package com.memecommerce.platform.aws.sqs;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;

public enum SqsGroupIdPrefix {
  PRODUCT_DRAFT_CREATED("product-draft-created"),
  PRODUCT_OUTBOX("product-outbox"),
  USER_OUTBOX("user-outbox");

  private final String value;

  SqsGroupIdPrefix(String value) {
    if (value == null || value.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "value는 필수입니다.");
    }
    this.value = value;
  }

  public String getValue() {
    return value;
  }
}
