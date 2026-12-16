package com.memecommerce.platform.aws.sqs;

import java.time.Clock;
import java.time.Instant;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityRequest;

public final class SqsRetryVisibility {
  private SqsRetryVisibility() {}
  public static void defer(SqsClient client, String queueUrl, String receiptHandle, Instant nextRetryAt, Clock clock) {
    if (client == null || queueUrl == null || receiptHandle == null) return;
    long seconds = Math.max(1, (nextRetryAt.toEpochMilli() - clock.millis() + 999) / 1000);
    client.changeMessageVisibility(ChangeMessageVisibilityRequest.builder().queueUrl(queueUrl)
        .receiptHandle(receiptHandle).visibilityTimeout((int) Math.min(43200, seconds)).build());
  }
}
