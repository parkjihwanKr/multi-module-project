package com.memecommerce.platform.aws.sqs;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;

public final class SqsPublishTargets {
  private SqsPublishTargets() {}

  public static String group(SqsGroupIdPrefix prefix, String id) {
    if (prefix == null) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "prefix는 필수입니다.");
    }
    return group(prefix.getValue(), id);
  }

  public static String group(String prefix, String id) {
    if (prefix == null || prefix.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "prefix는 필수입니다.");
    }
    if (id == null || id.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "id는 필수입니다.");
    }
    return prefix + "#" + id;
  }

  public static String dedup(String id) {
    if (id == null || id.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "id는 필수입니다.");
    }
    return id;
  }

  public static boolean isFifoQueueUrl(String queueUrl) {
    return queueUrl != null && queueUrl.endsWith(SqsConstants.FIFO);
  }

  public static boolean isDlqUrl(String queueUrl) {
    return queueUrl != null && queueUrl.endsWith(SqsConstants.DLQ);
  }
}

