package com.memecommerce.payment.app.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.ConfirmMemeEmojiRegistrationPaymentCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.payment.contract.event.ConsumePaymentOutboxEvent;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PaymentEventApplicationServiceImplV1Test {
  private PaymentCommandServiceV1 paymentCommandService;
  private PaymentOutboxProcessorServiceV1 outboxProcessorService;
  private EmojiItemEntitlementCommandOutboundPortV1 entitlementPort;
  private EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private MemeEmojiCommandOutboundPortV1 memeEmojiCommandOutboundPort;
  private PaymentOutboundPortV1 paymentOutboundPort;
  private PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private OrderOutboundPortV1 orderOutboundPort;
  private PromotionCommandOutboundPortV1 promotionCommandOutboundPort;
  private CartOutboundPortV1 cartOutboundPort;
  private PaymentEventApplicationServiceImplV1 service;

  @BeforeEach
  void setUp() {
    paymentCommandService = mock(PaymentCommandServiceV1.class);
    outboxProcessorService = mock(PaymentOutboxProcessorServiceV1.class);
    entitlementPort = mock(EmojiItemEntitlementCommandOutboundPortV1.class);
    emojiQueryOutboundPort = mock(EmojiQueryOutboundPortV1.class);
    memeEmojiQueryOutboundPort = mock(MemeEmojiQueryOutboundPortV1.class);
    memeEmojiCommandOutboundPort = mock(MemeEmojiCommandOutboundPortV1.class);
    paymentOutboundPort = mock(PaymentOutboundPortV1.class);
    paymentProviderGatewayService = mock(PaymentProviderGatewayServiceV1.class);
    orderOutboundPort = mock(OrderOutboundPortV1.class);
    promotionCommandOutboundPort = mock(PromotionCommandOutboundPortV1.class);
    cartOutboundPort = mock(CartOutboundPortV1.class);
    service =
        new PaymentEventApplicationServiceImplV1(
            paymentCommandService,
            outboxProcessorService,
            paymentOutboundPort,
            paymentProviderGatewayService,
            entitlementPort,
            emojiQueryOutboundPort,
            memeEmojiQueryOutboundPort,
            memeEmojiCommandOutboundPort,
            orderOutboundPort,
            promotionCommandOutboundPort,
            cartOutboundPort,
            Clock.systemUTC());
  }

  @Test
  void consume_transientFailureRequeuesInsteadOfPermanentlySkippingOnRedelivery() {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);
    doThrow(new UnsupportedOperationException("temporary failure"))
        .when(paymentCommandService)
        .confirmAsync("payment-1", "outbox-1");

    assertThrows(
        UnsupportedOperationException.class,
        () -> service.consume(ConsumePaymentOutboxRequest.of(List.of(confirmedEvent("EMOJI")))));

    verify(outboxProcessorService).requeue("outbox-1", "CONSUME_FAILED");
    verify(outboxProcessorService, never()).markFailed("outbox-1");
    verify(outboxProcessorService, never()).markDone("outbox-1");
  }

  @Test
  void consume_confirmedEmoji_grantsDdbEntitlementBeforeCompletingOutbox() {
    ConsumePaymentOutboxEvent event = confirmedEvent("EMOJI");
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);
    when(emojiQueryOutboundPort.getSnapshotById("emoji-1"))
        .thenReturn(
            EmojiPackSnapshot.builder()
                .primaryImageKey("cover.png")
                .imageKeys(List.of("cover.png"))
                .build());

    service.consume(ConsumePaymentOutboxRequest.of(List.of(event)));

    verify(paymentCommandService).confirmAsync("payment-1", "outbox-1");
    verify(cartOutboundPort, never()).confirmPayment(any());
    ArgumentCaptor<GrantPurchasedEmojiItemEntitlementCommand> captor =
        ArgumentCaptor.forClass(GrantPurchasedEmojiItemEntitlementCommand.class);
    verify(entitlementPort).grantPurchasedItem(captor.capture());
    GrantPurchasedEmojiItemEntitlementCommand command = captor.getValue();
    assertEquals("order-1", command.getOrderId());
    assertEquals("payment-1", command.getPaymentId());
    assertEquals("user-1", command.getUserSub());
    assertEquals("EMOJI", command.getItemType());
    assertEquals("emoji-1", command.getItemId());
    assertEquals("purchase-key-1", command.getIdempotencyKey());
    verify(outboxProcessorService).markDone("outbox-1");
  }

  @Test
  void consume_confirmedMemeEmoji_grantsDdbEntitlement() {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);
    when(memeEmojiQueryOutboundPort.getSnapshotById("emoji-1"))
        .thenReturn(
            MemeEmojiPackSnapshot.builder()
                .emojiId("base-emoji-1")
                .primaryImageKey("cover.png")
                .build());
    when(emojiQueryOutboundPort.getSnapshotById("base-emoji-1"))
        .thenReturn(EmojiPackSnapshot.builder().isDerivative(false).build());

    service.consume(ConsumePaymentOutboxRequest.of(List.of(confirmedEvent("MEME_EMOJI"))));

    verify(entitlementPort)
        .grantPurchasedItem(any(GrantPurchasedEmojiItemEntitlementCommand.class));
  }

  @Test
  void consume_confirmedProduct_doesNotCreateEmojiEntitlement() {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);

    service.consume(ConsumePaymentOutboxRequest.of(List.of(confirmedEvent("PRODUCT"))));

    verify(entitlementPort, never()).grantPurchasedItem(any());
    verify(outboxProcessorService).markDone("outbox-1");
  }

  @Test
  void consume_productAndMemeEmojiCompletesOrderAndGrantsOnlyMemeEmoji() {
    assertLineOrder(
        List.of(line(OrderType.PRODUCT, "product-1", 2), line(OrderType.MEME_EMOJI, "meme-1", 1)),
        List.of("MEME_EMOJI#meme-1"));
  }

  @Test
  void consume_memeEmojiAndEmojiGrantsBothDistinctEntitlements() {
    assertLineOrder(
        List.of(line(OrderType.MEME_EMOJI, "meme-1", 1), line(OrderType.EMOJI, "emoji-1", 1)),
        List.of("MEME_EMOJI#meme-1", "EMOJI#emoji-1"));
  }

  private void assertLineOrder(List<OrderLine> lines, List<String> expectedKeys) {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);
    when(orderOutboundPort.getById("order-1"))
        .thenReturn(
            OrderSnapshot.from(
                Order.builder()
                    .id("order-1")
                    .orderedSub("user-1")
                    .idempotencyKey("prepare-key-1")
                    .status(OrderStatus.PAYMENT_CONFIRMING)
                    .totalPrice(BigDecimal.valueOf(12900))
                    .quantity(3L)
                    .lines(lines)
                    .build()));
    when(memeEmojiQueryOutboundPort.getSnapshotById("meme-1"))
        .thenReturn(
            MemeEmojiPackSnapshot.builder()
                .emojiId("base-emoji-1")
                .primaryImageKey("meme.png")
                .build());
    when(emojiQueryOutboundPort.getSnapshotById("base-emoji-1"))
        .thenReturn(EmojiPackSnapshot.builder().isDerivative(false).build());
    when(emojiQueryOutboundPort.getSnapshotById("emoji-1"))
        .thenReturn(
            EmojiPackSnapshot.builder()
                .primaryImageKey("emoji.png")
                .imageKeys(List.of("emoji.png"))
                .isDerivative(false)
                .build());

    service.consume(ConsumePaymentOutboxRequest.of(List.of(confirmedEvent("ORDER"))));

    verify(orderOutboundPort).completeLinePayment("order-1", "purchase-key-1");
    verify(paymentCommandService).confirmAsync("payment-1", "outbox-1");
    ArgumentCaptor<ConfirmCartPaymentCommand> cartCommand =
        ArgumentCaptor.forClass(ConfirmCartPaymentCommand.class);
    verify(cartOutboundPort).confirmPayment(cartCommand.capture());
    assertEquals("order-1", cartCommand.getValue().getOrderId());
    assertEquals("user-1", cartCommand.getValue().getOrderedSub());
    assertEquals(
        lines.stream().map(line -> "cart-" + line.getTargetId()).toList(),
        cartCommand.getValue().getItems().stream()
            .map(ConfirmCartPaymentCommand.Item::cartItemId)
            .toList());
    ArgumentCaptor<GrantPurchasedEmojiItemEntitlementCommand> captor =
        ArgumentCaptor.forClass(GrantPurchasedEmojiItemEntitlementCommand.class);
    org.mockito.Mockito.verify(entitlementPort, org.mockito.Mockito.times(expectedKeys.size()))
        .grantPurchasedItem(captor.capture());
    assertEquals(
        expectedKeys.stream().map(key -> "order-1#" + key).toList(),
        captor.getAllValues().stream()
            .map(GrantPurchasedEmojiItemEntitlementCommand::getEntitlementKey)
            .toList());
    verify(outboxProcessorService).markDone("outbox-1");
  }

  private static OrderLine line(OrderType type, String id, long quantity) {
    return OrderLine.builder()
        .targetType(type)
        .targetId(id)
        .quantity(quantity)
        .cartItemId("cart-" + id)
        .unitPrice(BigDecimal.valueOf(100))
        .totalPrice(BigDecimal.valueOf(100 * quantity))
        .reservationId(type == OrderType.PRODUCT ? "order-1#" + id : null)
        .build();
  }

  @Test
  void consume_confirmedMemeEmojiRegistration_confirmsRegistrationWithoutEntitlement() {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);

    service.consume(
        ConsumePaymentOutboxRequest.of(List.of(confirmedEvent("MEME_EMOJI_REGISTRATION"))));

    ArgumentCaptor<ConfirmMemeEmojiRegistrationPaymentCommand> command =
        ArgumentCaptor.forClass(ConfirmMemeEmojiRegistrationPaymentCommand.class);
    verify(memeEmojiCommandOutboundPort).confirmRegistrationPayment(command.capture());
    assertEquals("emoji-1", command.getValue().getMemeEmojiId());
    verify(entitlementPort, never()).grantPurchasedItem(any());
    verify(outboxProcessorService).markDone("outbox-1");
  }

  @Test
  void consume_refundPromotionRegistrationRequestsProviderRefundAndMarksPaymentRefunded() {
    when(outboxProcessorService.claimForConsume("outbox-1")).thenReturn(true);
    when(paymentOutboundPort.getRefundSnapshot(any()))
        .thenReturn(
            RefundPaymentSnapshot.of(
                "order-1",
                "promotion-1",
                "seller-1",
                "refund-key-1",
                "TOSS",
                "CARD",
                "payment-key-1",
                35_000L,
                "KRW",
                "사용자 요청",
                1L));
    when(paymentProviderGatewayService.refund(any()))
        .thenReturn(
            RefundProviderResult.of(
                "TOSS",
                "payment-key-1",
                "order-1",
                "KRW",
                "CARD",
                "CANCELED",
                "KR",
                "사용자 요청",
                OffsetDateTime.parse("2026-09-19T00:00:00Z"),
                35_000L,
                0L,
                "DONE"));

    service.consume(
        ConsumePaymentOutboxRequest.of(
            List.of(
                new ConsumePaymentOutboxEvent(
                    "outbox-1",
                    "PAYMENT_REFUND_REQUESTED",
                    "payment-1",
                    "PROMOTION_REGISTRATION",
                    "promotion-1",
                    "order-1",
                    "seller-1",
                    "refund-key-1"))));

    ArgumentCaptor<RefundOrderProviderCommand> providerCommand =
        ArgumentCaptor.forClass(RefundOrderProviderCommand.class);
    verify(paymentProviderGatewayService).refund(providerCommand.capture());
    assertEquals("order-1", providerCommand.getValue().getOrderId());
    assertEquals("payment-key-1", providerCommand.getValue().getPaymentKey());
    assertEquals(35_000L, providerCommand.getValue().getCancelAmount().longValueExact());

    ArgumentCaptor<RefundPaymentTxnCommand> paymentCommand =
        ArgumentCaptor.forClass(RefundPaymentTxnCommand.class);
    verify(paymentCommandService).refund(paymentCommand.capture());
    assertEquals("order-1", paymentCommand.getValue().getOrderId());
    assertEquals("DONE", paymentCommand.getValue().getCancelStatus());
    verify(promotionCommandOutboundPort, never()).cancelForRefund(any());
    verify(outboxProcessorService).markDone("outbox-1");
  }

  @Test
  void consume_refundCompleted_finalizesOrderAndMarksOutboxDone() {
    when(outboxProcessorService.claimForConsume("outbox-2")).thenReturn(true);

    service.consume(
        ConsumePaymentOutboxRequest.of(
            List.of(
                new ConsumePaymentOutboxEvent(
                    "outbox-2",
                    "ORDER_REFUND_COMPLETED",
                    "payment-1",
                    "PROMOTION_REGISTRATION",
                    "promotion-1",
                    "order-1",
                    "user-1",
                    "REFUNDING#refund-1"))));

    ArgumentCaptor<CompleteRefundOrderCommand> command =
        ArgumentCaptor.forClass(CompleteRefundOrderCommand.class);
    verify(orderOutboundPort).completeRefund(command.capture());
    assertEquals("order-1", command.getValue().getOrderId());
    assertEquals("REFUNDING#refund-1", command.getValue().getIdempotencyKey());
    ArgumentCaptor<CancelPromotionForRefundCommand> promotionCommand =
        ArgumentCaptor.forClass(CancelPromotionForRefundCommand.class);
    verify(promotionCommandOutboundPort).cancelForRefund(promotionCommand.capture());
    assertEquals("promotion-1", promotionCommand.getValue().promotionId());
    verify(outboxProcessorService).markDone("outbox-2");
    verify(paymentCommandService, never()).refund(any());
  }

  private ConsumePaymentOutboxEvent confirmedEvent(String targetType) {
    return new ConsumePaymentOutboxEvent(
        "outbox-1",
        "PAYMENT_CONFIRMED",
        "payment-1",
        targetType,
        "emoji-1",
        "order-1",
        "user-1",
        "purchase-key-1");
  }
}
