package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.order.contract.app.BurstPrepareEmojiItemOrderApplicationServiceV1;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityRequest;

class CostOptimizedBurstEmojiItemOrderRetryVisibilityTest {
  @Test void persistedJitterDefersFirstFailureAndKeepsFollowingFifoMessageUnacknowledged() {
    var now = Instant.parse("2026-10-12T00:00:00Z");
    var app = mock(BurstPrepareEmojiItemOrderApplicationServiceV1.class);
    var sqs = mock(SqsClient.class);
    var context = mock(Context.class);
    when(context.getRemainingTimeInMillis()).thenReturn(30000);
    doThrow(new RetryDeferredException(now.plusSeconds(12))).when(app).consume(any());
    var handler = new ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler(app, sqs, "queue", Clock.fixed(now, ZoneOffset.UTC));
    var first = new SQSEvent.SQSMessage(); first.setMessageId("1"); first.setReceiptHandle("receipt"); first.setBody("{}");
    var second = new SQSEvent.SQSMessage(); second.setMessageId("2"); second.setBody("{}");
    var event = new SQSEvent(); event.setRecords(List.of(first, second));
    var response = handler.handleRequest(event, context);
    assertEquals(List.of("1", "2"), response.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    var changed = ArgumentCaptor.forClass(ChangeMessageVisibilityRequest.class);
    verify(sqs).changeMessageVisibility(changed.capture());
    assertEquals(12, changed.getValue().visibilityTimeout());
    assertEquals("receipt", changed.getValue().receiptHandle());
    verify(app, times(1)).consume(any());
  }
  @Test void databaseFailureBeforeClaimUsesVisibilityFallback() {
    var now = Instant.parse("2026-10-12T00:00:00Z");
    var app = mock(BurstPrepareEmojiItemOrderApplicationServiceV1.class);
    var sqs = mock(SqsClient.class);
    doThrow(new IllegalStateException("DDB unavailable")).when(app).consume(any());
    var handler = new ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler(app, sqs, "queue", Clock.fixed(now, ZoneOffset.UTC));
    var first = new SQSEvent.SQSMessage(); first.setMessageId("1"); first.setReceiptHandle("receipt"); first.setBody("{}");
    first.setAttributes(java.util.Map.of("ApproximateReceiveCount", "1"));
    var second = new SQSEvent.SQSMessage(); second.setMessageId("2"); second.setBody("{}");
    var event = new SQSEvent(); event.setRecords(List.of(first, second));
    var response = handler.handleRequest(event, null);
    assertEquals(List.of("1", "2"), response.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    var changed = ArgumentCaptor.forClass(ChangeMessageVisibilityRequest.class);
    verify(sqs).changeMessageVisibility(changed.capture());
    assertTrue(changed.getValue().visibilityTimeout() >= 1 && changed.getValue().visibilityTimeout() <= 5);
    verify(app, times(1)).consume(any());
  }
}
