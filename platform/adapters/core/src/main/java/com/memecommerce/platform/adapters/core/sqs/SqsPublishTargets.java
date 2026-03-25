package com.memecommerce.platform.adapters.core.sqs;

// FIFO groupId/dedupId 규칙을 공통화
public final class SqsPublishTargets {
  private SqsPublishTargets() {}

  public static String group(String prefix, String id) {
    return prefix + "#" + id;
  }

  public static String dedup(String id) {
    return id;
  }

  public static boolean isFifoQueueUrl(String queueUrl) {
    return queueUrl != null && queueUrl.endsWith(SqsConstants.FIFO);
  }

  public static boolean isDlqUrl(String queueUrl) {
    return queueUrl != null && queueUrl.endsWith(SqsConstants.DLQ);
  }
}

