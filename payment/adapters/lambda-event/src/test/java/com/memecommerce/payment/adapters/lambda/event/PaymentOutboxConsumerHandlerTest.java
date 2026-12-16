package com.memecommerce.payment.adapters.lambda.event;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentOutboxConsumerHandlerTest {
  private final PaymentEventApplicationServiceV1 app = mock(PaymentEventApplicationServiceV1.class);
  private final PaymentOutboxConsumerHandler handler = new PaymentOutboxConsumerHandler(app);
  private final Context context = mock(Context.class);

  @Test
  void retriesFailureAndAllRemainingMessages() {
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    doNothing().doThrow(new IllegalStateException("DDB unavailable")).when(app).consume(any());
    var response = handler.handleRequest(event(message("1"), message("2"), message("3")), context);
    assertEquals(List.of("2", "3"), response.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    verify(app, times(2)).consume(any());
  }

  @Test
  void acknowledgesEntireSuccessfulBatch() {
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    assertTrue(handler.handleRequest(event(message("1"), message("2")), context).getBatchItemFailures().isEmpty());
    verify(app, times(2)).consume(any());
  }

  private static SQSEvent event(SQSEvent.SQSMessage... messages) {
    var event = new SQSEvent();
    event.setRecords(List.of(messages));
    return event;
  }

  @Test void persistedRetryTimeChangesVisibilityAndKeepsBatchUnacknowledged() {
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    var sqs = mock(software.amazon.awssdk.services.sqs.SqsClient.class);
    var durable = new PaymentOutboxConsumerHandler(app, sqs, "queue");
    var first = message("1"); first.setReceiptHandle("receipt");
    doThrow(new com.memecommerce.common.contract.retry.RetryDeferredException(java.time.Instant.now().plusSeconds(20)))
        .when(app).consume(any());
    var response = durable.handleRequest(event(first, message("2")), context);
    assertEquals(List.of("1", "2"), response.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    verify(sqs).changeMessageVisibility(any(software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityRequest.class));
    verify(app, times(1)).consume(any());
  }
  private static SQSEvent.SQSMessage message(String id) {
    var message = new SQSEvent.SQSMessage();
    message.setMessageId(id);
    message.setBody("{\"outboxId\":\"outbox-" + id + "\",\"eventType\":\"PAYMENT_CONFIRMED\",\"paymentId\":\"payment-1\",\"targetType\":\"ORDER\",\"targetId\":\"order-1\",\"orderId\":\"order-1\",\"orderedSub\":\"buyer\",\"idempotencyKey\":\"confirm-key-1\"}");
    return message;
  }
}
