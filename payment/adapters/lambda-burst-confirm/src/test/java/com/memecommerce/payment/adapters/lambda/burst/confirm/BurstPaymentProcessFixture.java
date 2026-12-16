package com.memecommerce.payment.adapters.lambda.burst.confirm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.*;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import com.memecommerce.order.adapters.lambda.burst.prepare.BurstProductOrderFixture;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.ddb.service.OrderLineServiceImplV1;
import com.memecommerce.order.app.line.OrderLineApplicationServiceImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryOrderTxnOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.repository.InventoryOrderTxnDdbAdapterV1;
import com.memecommerce.order.infra.event.export.repository.OrderOutboundDdbAdapterV1;
import com.memecommerce.order.infra.event.export.service.OrderExportServiceImplV1;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.payment.adapters.lambda.event.*;
import com.memecommerce.payment.app.ConfirmOrderPaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.event.PaymentEventApplicationServiceImplV1;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.repository.*;
import com.memecommerce.payment.infra.service.*;
import com.memecommerce.payment.infra.validator.*;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.*;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** 실제 주문·결제 핸들러와 app/infra/Order Export를 조립한다. AWS SDK와 PG만 대체한다. */
final class BurstPaymentProcessFixture {
  final BurstProductOrderFixture order = new BurstProductOrderFixture(100);
  final LocalPaymentStorage storage = new LocalPaymentStorage();
  final OrderOutboundPortV1 orders;
  final PaymentProviderGatewayServiceV1 provider = mock(PaymentProviderGatewayServiceV1.class);
  final Map<String, ConfirmProviderResult> approvals = new ConcurrentHashMap<>();
  final BurstConfirmPaymentHandlerV2 handler;
  final PaymentOutboxStreamHandler stream;
  final PaymentOutboxConsumerHandler consumer;
  volatile long providerDelayMs;

  BurstPaymentProcessFixture() {
    var clock = Clock.fixed(BurstProductOrderFixture.NOW, ZoneOffset.UTC);
    when(order.context.getLogger()).thenReturn(mock(LambdaLogger.class));
    // 1) 실제 주문 Export를 연결하여 예약 소비까지 처리한다.
    orders = spy(new OrderExportServiceImplV1(clock, new OrderOutboundDdbAdapterV1(
        order.ddb, "orders", "outbox", new OrderOutboundValidator(),
        new OrderLineApplicationServiceImplV1(
            new OrderLineServiceImplV1(new OrderLineDdbAdapterV1(order.ddb, "orders", "outbox", "reservations")),
            new InventoryOrderTxnOutboundPortImplV1(new InventoryOrderTxnDdbAdapterV1(order.ddb, "inventory", null, null))))));
    when(provider.confirmAndApply(any())).thenAnswer(i -> {
      ConfirmApplyProviderCommand command = i.getArgument(0);
      if (providerDelayMs > 0) Thread.sleep(providerDelayMs);
      return approvals.computeIfAbsent(command.getIdempotencyKey(), key ->
          new ConfirmProviderResult(command.getProvider(), command.getPaymentKey(), "receipt",
              BurstProductOrderFixture.NOW.toString(), "DONE", command.getTotalPrice().longValueExact(), "KRW", "CARD"));
    });
    // 2) 결제 저장과 후속 처리는 실제 구현체를 사용한다.
    var command = new PaymentCommandServiceImplV1(clock, new PaymentFactory(),
        new PaymentAtomicDdbAdapterV1(storage.ddb, "payments", new PaymentValidator()),
        new PaymentTxnDdbAdapterV2(storage.ddb, "payments", "payment-outbox"));
    var processor = new PaymentOutboxProcessorServiceImplV1(clock,
        new PaymentOutboxDdbAdapterV1(storage.ddb, "payment-outbox", new PaymentOutboxValidator()),
        new SqsEventPublisher(storage.sqs, JsonMapperFactory.defaultMapper()), "https://sqs.local/payment-outbox");
    handler = new BurstConfirmPaymentHandlerV2(new ConfirmOrderPaymentApplicationServiceImplV1(
        new ConfirmPaymentPolicyImplV1(), command, provider, () -> orders));
    var app = new PaymentEventApplicationServiceImplV1(command, processor,
        mock(PaymentOutboundPortV1.class), provider, mock(EmojiItemEntitlementCommandOutboundPortV1.class),
        mock(EmojiQueryOutboundPortV1.class), mock(MemeEmojiQueryOutboundPortV1.class),
        mock(MemeEmojiCommandOutboundPortV1.class), orders, mock(PromotionCommandOutboundPortV1.class),
        mock(CartOutboundPortV1.class), clock);
    stream = new PaymentOutboxStreamHandler(app);
    consumer = new PaymentOutboxConsumerHandler(app);
  }

  record Prepared(String sub, String orderId, String paymentKey) {}

  Prepared prepare(String sub, int quantity) throws Exception {
    String intakeKey = UUID.randomUUID().toString();
    var response = order.handler.handleRequest(BurstProductOrderFixture.event(sub, intakeKey, quantity), order.context);
    assertEquals(202, response.getStatusCode(), response.getBody());
    String requestId = JsonMapperFactory.defaultMapper().readTree(response.getBody()).path("data").path("requestId").asText();
    order.drain();
    var status = order.queue.getStatus(requestId, sub).orElseThrow();
    assertEquals("SUCCEEDED", status.status());
    return new Prepared(sub, status.orderId(), UUID.randomUUID().toString());
  }

  APIGatewayV2HTTPEvent event(Prepared prepared) {
    var event = BurstProductOrderFixture.event(prepared.sub(), prepared.paymentKey(), 1);
    event.setBody("{\"orderId\":\"" + prepared.orderId()
        + "\",\"providerCode\":\"TOSS\",\"paymentKey\":\"pg-" + prepared.paymentKey() + "\"}");
    return event;
  }

  DynamodbEvent streamEvent() {
    var event = new DynamodbEvent();
    event.setRecords(storage.outboxes().keySet().stream().map(id -> {
      var record = new DynamodbEvent.DynamodbStreamRecord();
      record.setEventName("INSERT");
      record.setDynamodb(new StreamRecord().withNewImage(Map.of("id",
          new com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue().withS(id))));
      return record;
    }).toList());
    return event;
  }

  void publish() { stream.handleRequest(streamEvent(), order.context); }

  void consume() {
    for (int offset = 0; offset < storage.messages.size(); offset += 10) {
      var event = new SQSEvent();
      event.setRecords(new ArrayList<>(storage.messages.subList(offset, Math.min(offset + 10, storage.messages.size()))));
      assertTrue(consumer.handleRequest(event, order.context).getBatchItemFailures().isEmpty());
    }
  }

  void assertStatus(String payment, String outbox) {
    assertFalse(storage.payments().isEmpty());
    assertFalse(storage.outboxes().isEmpty());
    storage.payments().forEach((id, row) -> assertEquals(payment, row.get("status").s(), id));
    storage.outboxes().forEach((id, row) -> assertEquals(outbox, row.get("status").s(), id));
  }
}
