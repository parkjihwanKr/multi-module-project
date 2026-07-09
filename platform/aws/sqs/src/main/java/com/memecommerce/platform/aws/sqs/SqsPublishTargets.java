package com.memecommerce.platform.aws.sqs;

public final class SqsPublishTargets {
  private SqsPublishTargets() {}

  public static String group(SqsGroupIdPrefix prefix, String id) {
    if (prefix == null) {
      throw new IllegalArgumentException("prefix must not be null");
    }
    return group(prefix.getValue(), id);
  }

  public static String group(String prefix, String id) {
    if (prefix == null || prefix.isBlank()) {
      throw new IllegalArgumentException("prefix must not be blank");
    }
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("id must not be blank");
    }
    return prefix + "#" + id;
  }

  public static String dedup(String id) {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("id must not be blank");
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

