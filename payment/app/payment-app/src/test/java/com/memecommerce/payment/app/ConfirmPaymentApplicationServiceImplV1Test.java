package com.memecommerce.payment.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentProviderStatus;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConfirmPaymentApplicationServiceImplV1Test {
  private PaymentCommandServiceV1 paymentCommandService;
  private PaymentProviderGatewayServiceV1 providerGateway;
  private OrderOutboundPortV1 orderPort;
  private InventoryOutboxOutboundPortV1 inventoryPort;
  private InventoryReservationEventOutboundPortV1 reservationPort;
  private PromotionOutboxOutboundPortV1 promotionOutboxPort;
  private ConfirmPaymentApplicationServiceImplV1 service;

  @BeforeEach
  void setUp() {
    paymentCommandService = mock(PaymentCommandServiceV1.class);
    providerGateway = mock(PaymentProviderGatewayServiceV1.class);
    orderPort = mock(OrderOutboundPortV1.class);
    inventoryPort = mock(InventoryOutboxOutboundPortV1.class);
    reservationPort = mock(InventoryReservationEventOutboundPortV1.class);
    promotionOutboxPort = mock(PromotionOutboxOutboundPortV1.class);
    service =
        new ConfirmPaymentApplicationServiceImplV1(
            mock(ConfirmPaymentPolicy.class),
            paymentCommandService,
            providerGateway,
            new PaymentCompensateApplicationServiceImplV1(() -> providerGateway),
            () -> orderPort,
            () -> promotionOutboxPort,
            () -> inventoryPort,
            () -> reservationPort,
            new ConfirmOrderPaymentApplicationServiceImplV1(new ConfirmPaymentPolicyImplV1(),
                paymentCommandService, providerGateway, () -> orderPort));
    when(providerGateway.confirmAndApply(any())).thenReturn(providerResult());
  }

  @Test
  void confirmProduct_emitsOrderReservationAndInventoryDecrement() {
    when(paymentCommandService.createTarget(any()))
        .thenReturn(payment(PaymentItemTargetType.PRODUCT));

    service.confirmTarget(request("PRODUCT"));

    ArgumentCaptor<PutPaymentConfirmedOrderOutboxCommand> order =
        ArgumentCaptor.forClass(PutPaymentConfirmedOrderOutboxCommand.class);
    ArgumentCaptor<ConfirmInventoryReservationEventCommand> reservation =
        ArgumentCaptor.forClass(ConfirmInventoryReservationEventCommand.class);
    ArgumentCaptor<ConfirmPaymentInventoryEventCommand> inventory =
        ArgumentCaptor.forClass(ConfirmPaymentInventoryEventCommand.class);
    verify(orderPort).putPaymentConfirmedOutbox(order.capture());
    verify(reservationPort).confirm(reservation.capture());
    verify(inventoryPort).confirmPayment(inventory.capture());
    assertEquals("PAID", order.getValue().getNextStatus());
    assertEquals("order-1", reservation.getValue().getOrderId());
    assertEquals(2L, reservation.getValue().getQuantity());
    assertEquals("product-1", inventory.getValue().getProductId());
    assertEquals(2L, inventory.getValue().getQuantity());
  }

  @Test
  void confirmEmoji_marksOrderPaidWithoutInventoryEvents() {
    when(paymentCommandService.createTarget(any()))
        .thenReturn(payment(PaymentItemTargetType.EMOJI));

    service.confirmTarget(request("EMOJI"));

    ArgumentCaptor<PutPaymentConfirmedOrderOutboxCommand> order =
        ArgumentCaptor.forClass(PutPaymentConfirmedOrderOutboxCommand.class);
    verify(orderPort).putPaymentConfirmedOutbox(order.capture());
    assertEquals("PAID", order.getValue().getNextStatus());
    verify(reservationPort, never()).confirm(any());
    verify(inventoryPort, never()).confirmPayment(any());
  }

  @Test
  void confirmMemeEmoji_marksOrderPaidWithoutInventoryEvents() {
    when(paymentCommandService.createTarget(any()))
        .thenReturn(payment(PaymentItemTargetType.MEME_EMOJI));

    service.confirmTarget(request("MEME_EMOJI"));

    ArgumentCaptor<PutPaymentConfirmedOrderOutboxCommand> order =
        ArgumentCaptor.forClass(PutPaymentConfirmedOrderOutboxCommand.class);
    verify(orderPort).putPaymentConfirmedOutbox(order.capture());
    assertEquals("PAID", order.getValue().getNextStatus());
    verify(reservationPort, never()).confirm(any());
    verify(inventoryPort, never()).confirmPayment(any());
  }

  @Test
  void confirmMemeEmojiRegistration_completesOrderWithoutCheckingPurchasedCatalogItem() {
    when(paymentCommandService.createTarget(any()))
        .thenReturn(payment(PaymentItemTargetType.MEME_EMOJI_REGISTRATION));

    service.confirmTarget(request("MEME-EMOJI-REGISTRATION"));

    verify(orderPort).putPaymentConfirmedOutbox(any(PutPaymentConfirmedOrderOutboxCommand.class));
    verify(orderPort, never()).hasPurchasedCatalogItem(any(), any(), any());
    verify(reservationPort, never()).confirm(any());
    verify(inventoryPort, never()).confirmPayment(any());
  }

  @Test
  void confirmPromotionRegistrationSendsFinalsPendingToPromotionOutbox() {
    when(paymentCommandService.createTarget(any()))
        .thenReturn(payment(PaymentItemTargetType.PROMOTION_REGISTRATION));

    service.confirmTarget(request("PROMOTION_REGISTRATION"));

    ArgumentCaptor<PutPaymentConfirmedPromotionOutboxCommand> outbox =
        ArgumentCaptor.forClass(PutPaymentConfirmedPromotionOutboxCommand.class);
    verify(promotionOutboxPort).confirmPayment(outbox.capture());
    assertEquals("FINALS_PENDING", outbox.getValue().getNextStatus());
  }

  @Test
  void confirmCatalogItem_rejectsAlreadyPurchasedItemBeforePgApproval() {
    when(orderPort.hasPurchasedCatalogItem("user-1", "product-1", "order-1")).thenReturn(true);

    assertThrows(PaymentCustomException.class, () -> service.confirmTarget(request("EMOJI")));

    verify(providerGateway, never()).confirmAndApply(any());
    verify(paymentCommandService, never()).createTarget(any());
  }

  @Test
  void confirmProductAndMemeEmojiUsesOneAggregatePayment() {
    assertAggregatePayment(
        List.of(line(OrderType.PRODUCT, "product-1", 2), line(OrderType.MEME_EMOJI, "meme-1", 1)));
  }

  @Test
  void confirmMemeEmojiAndEmojiUsesOneAggregatePayment() {
    assertAggregatePayment(
        List.of(line(OrderType.MEME_EMOJI, "meme-1", 1), line(OrderType.EMOJI, "emoji-1", 1)));
  }

  private void assertAggregatePayment(List<OrderLine> lines) {
    service =
        new ConfirmPaymentApplicationServiceImplV1(
            new ConfirmPaymentPolicyImplV1(),
            paymentCommandService,
            providerGateway,
            new PaymentCompensateApplicationServiceImplV1(() -> providerGateway),
            () -> orderPort,
            () -> promotionOutboxPort,
            () -> inventoryPort,
            () -> reservationPort,
            new ConfirmOrderPaymentApplicationServiceImplV1(new ConfirmPaymentPolicyImplV1(),
                paymentCommandService, providerGateway, () -> orderPort));
    Order order =
        Order.builder()
            .id("order-1")
            .orderedSub("user-1")
            .idempotencyKey("prepare-key-1")
            .status(OrderStatus.PAYMENT_PENDING)
            .totalPrice(BigDecimal.valueOf(12900))
            .quantity(3L)
            .lines(lines)
            .build();
    when(orderPort.getById("order-1")).thenReturn(OrderSnapshot.from(order));
    when(paymentCommandService.confirmSync(any()))
        .thenReturn(
            payment(PaymentItemTargetType.ORDER).toBuilder()
                .targetItemId("order-1")
                .status(PaymentStatus.PENDING)
                .build());

    var response =
        service.confirmOrder(
            ConfirmOrderPaymentRequest.of(
                "order-1", "user-1", "confirm-key-1", "TOSS", "provider-key-1", "KRW"));

    assertEquals("order-1", response.getOrderId());
    assertEquals(BigDecimal.valueOf(12900), response.getAmount());
    ArgumentCaptor<ConfirmApplyProviderCommand> provider =
        ArgumentCaptor.forClass(ConfirmApplyProviderCommand.class);
    verify(providerGateway).confirmAndApply(provider.capture());
    assertEquals(BigDecimal.valueOf(12900), provider.getValue().getTotalPrice());
    ArgumentCaptor<ConfirmPaymentCommand> payment =
        ArgumentCaptor.forClass(ConfirmPaymentCommand.class);
    verify(paymentCommandService).confirmSync(payment.capture());
    assertEquals("order-1", payment.getValue().getOrderId());
    assertEquals("order-1", payment.getValue().getTargetItemId());
    verify(orderPort)
        .claimLinePayment("order-1", "user-1", "confirm-key-1", "provider-key-1", "TOSS", "KRW");
    verify(orderPort, never()).putPaymentConfirmedOutbox(any());
    verify(inventoryPort, never()).confirmPayment(any());
    verify(reservationPort, never()).confirm(any());
  }

  private static OrderLine line(OrderType type, String id, long quantity) {
    return OrderLine.builder()
        .targetType(type)
        .targetId(id)
        .quantity(quantity)
        .unitPrice(BigDecimal.valueOf(100))
        .totalPrice(BigDecimal.valueOf(100 * quantity))
        .reservationId(type == OrderType.PRODUCT ? "order-1#" + id : null)
        .build();
  }

  private ConfirmTargetPaymentRequest request(String targetType) {
    return ConfirmTargetPaymentRequest.of(
        "user-1",
        targetType,
        "order-1",
        "product-1",
        "TOSS",
        "provider-key-1",
        new BigDecimal("12900"),
        2L,
        "confirm-key-1",
        "KRW");
  }

  private Payment payment(PaymentItemTargetType targetType) {
    return Payment.builder()
        .id("payment-1")
        .itemTargetType(targetType)
        .targetId("order-1")
        .targetItemId("product-1")
        .sub("user-1")
        .productQty(2L)
        .amount(new BigDecimal("12900"))
        .currency("KRW")
        .provider(PaymentProvider.TOSS)
        .paymentKeyId("provider-key-1")
        .paymentIntentId("confirm-key-1")
        .providerStatus(PaymentProviderStatus.DONE)
        .status(PaymentStatus.SUCCEEDED)
        .approvedAt(Instant.parse("2026-08-21T00:00:00Z"))
        .build();
  }

  private ConfirmProviderResult providerResult() {
    return new ConfirmProviderResult(
        "TOSS", "provider-key-1", "receipt", "2026-08-21T00:00:00Z", "DONE", 12900L, "KRW", "CARD");
  }
}
