package com.memecommerce.order.app.consumer.event;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.LookupProviderPaymentResult;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderExpiryReconciliationTest {
  private final OrderConsumerOutboxProcessorServiceV1 outbox =
      mock(OrderConsumerOutboxProcessorServiceV1.class);
  private final OrderOutboundPortV1 orders = mock(OrderOutboundPortV1.class);
  private final PaymentProviderGatewayServiceV1 provider =
      mock(PaymentProviderGatewayServiceV1.class);
  private final PaymentCommandServiceV1 payments = mock(PaymentCommandServiceV1.class);
  private final OrderConsumerEventServiceImplV1 service =
      new OrderConsumerEventServiceImplV1(
          outbox,
          mock(InventoryOutboxOutboundPortV1.class),
          mock(InventoryReservationEventOutboundPortV1.class),
          mock(PaymentEventOutboundPortV1.class),
          mock(EmojiItemEntitlementCommandOutboundPortV1.class),
          orders,
          provider,
          payments);

  private void consume() {
    OrderOutboxConsumeCommandMessage message =
        new OrderOutboxConsumeCommandMessage("m", "r", "{}", null);
    when(outbox.convertToMessageResult(message))
        .thenReturn(
            ConsumeOrderOutboxMessageResult.builder()
                .outboxId("ORDER_EXPIRE#o1")
                .orderId("o1")
                .type("ORDER_EXPIRE")
                .build());
    service.consume(new ConsumeOrderOutboxCommand(List.of(message)));
  }

  private OrderSnapshot confirming() {
    return OrderSnapshot.builder()
        .id("o1")
        .status("PAYMENT_CONFIRMING")
        .totalPrice(new BigDecimal("12000"))
        .confirmKey("k1")
        .confirmPaymentKey("pk1")
        .confirmProvider("TOSS")
        .confirmCurrency("KRW")
        .build();
  }

  @Test
  void pendingOrderExpiresAndReleasesReservation() {
    when(orders.getById("o1"))
        .thenReturn(OrderSnapshot.builder().status("PAYMENT_PENDING").build());
    consume();
    verify(outbox).expireLineOrder("o1");
    verify(outbox).markExpiryDone("ORDER_EXPIRE#o1");
  }

  @Test
  void approvedPaymentIsRecoveredBeforeExpiryIsMarkedDone() {
    when(orders.getById("o1")).thenReturn(confirming());
    when(provider.lookup("TOSS", "pk1"))
        .thenReturn(
            Optional.of(
                new LookupProviderPaymentResult(
                    "o1", "pk1", "DONE", 12000L, "KRW", "CARD", "2026-09-24T00:00:00Z", "{}")));
    consume();
    ArgumentCaptor<ConfirmPaymentCommand> captured =
        ArgumentCaptor.forClass(ConfirmPaymentCommand.class);
    verify(payments).confirmSync(captured.capture());
    org.junit.jupiter.api.Assertions.assertEquals("k1", captured.getValue().getIdempotencyKey());
    verify(outbox, never()).expireLineOrder(any());
    verify(outbox).markExpiryDone("ORDER_EXPIRE#o1");
  }

  @Test
  void unknownProviderResultKeepsStockReservedForRetry() {
    when(orders.getById("o1")).thenReturn(confirming());
    when(provider.lookup("TOSS", "pk1")).thenReturn(Optional.empty());
    assertThrows(OrderCustomException.class, this::consume);
    verify(outbox, never()).expireLineOrder(any());
    verify(outbox, never()).markExpiryDone(any());
  }
}
