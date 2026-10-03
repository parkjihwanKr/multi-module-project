package com.memecommerce.payment.adapters.lambda.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PaymentOutboxConsumerHandlerTest {
  private PaymentEventApplicationServiceV1 applicationService;
  private Context context;
  private PaymentOutboxConsumerHandler handler;

  @BeforeEach
  void setUp() {
    applicationService = mock(PaymentEventApplicationServiceV1.class);
    context = mock(Context.class);
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    handler = new PaymentOutboxConsumerHandler(applicationService);
  }

  @Test
  void constructor_rejectsNullApplicationService() {
    assertThrows(IllegalArgumentException.class, () -> new PaymentOutboxConsumerHandler(null));
  }

  @Test
  void consume_emptyEvent_acknowledgesWithoutCallingApplicationService() {
    assertEquals(List.of(), handler.handleRequest(null, context).getBatchItemFailures());
    verify(applicationService, never()).consume(any());
  }

  @Test
  void consume_validMessage_convertsOutboxEventAndAcknowledges() {
    SQSBatchResponse response =
        handler.handleRequest(event(message("message-1", validBody())), context);

    assertEquals(List.of(), response.getBatchItemFailures());
    ArgumentCaptor<ConsumePaymentOutboxRequest> captor =
        ArgumentCaptor.forClass(ConsumePaymentOutboxRequest.class);
    verify(applicationService).consume(captor.capture());
    var event = captor.getValue().getEvents().get(0);
    assertEquals("outbox-1", event.getOutboxId());
    assertEquals("PAYMENT_CONFIRMED", event.getEventType());
    assertEquals("payment-1", event.getPaymentId());
    assertEquals("order-1", event.getOrderId());
  }

  @Test
  void consume_invalidAndFailedMessages_returnsPartialFailuresAndContinues() {
    doThrow(new IllegalStateException("consumer failed"))
        .when(applicationService)
        .consume(any(ConsumePaymentOutboxRequest.class));

    SQSBatchResponse response =
        handler.handleRequest(
            event(message("invalid", "not-json"), message("failed", validBody()), null), context);

    assertEquals(
        List.of("invalid", "failed"),
        response.getBatchItemFailures().stream()
            .map(SQSBatchResponse.BatchItemFailure::getItemIdentifier)
            .toList());
    verify(applicationService).consume(any(ConsumePaymentOutboxRequest.class));
  }

  private SQSEvent event(SQSEvent.SQSMessage... messages) {
    SQSEvent event = new SQSEvent();
    event.setRecords(java.util.Arrays.asList(messages));
    return event;
  }

  private SQSEvent.SQSMessage message(String messageId, String body) {
    SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
    message.setMessageId(messageId);
    message.setBody(body);
    return message;
  }

  private String validBody() {
    return "{\"outboxId\":\"outbox-1\",\"eventType\":\"PAYMENT_CONFIRMED\",\"paymentId\":\"payment-1\",\"targetType\":\"PRODUCT\",\"targetId\":\"target-1\",\"orderId\":\"order-1\",\"orderedSub\":\"user-1\",\"idempotencyKey\":\"key-1\"}";
  }
}
