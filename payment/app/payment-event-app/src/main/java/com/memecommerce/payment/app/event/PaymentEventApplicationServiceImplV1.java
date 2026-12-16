package com.memecommerce.payment.app.event;

import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.usecase.command.ConfirmMemeEmojiRegistrationPaymentCommand;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.payment.contract.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.contract.event.ConsumePaymentOutboxEvent;
import com.memecommerce.payment.contract.event.EventType;
import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.payment.contract.usecase.request.PublishPaymentOutboxToQueueRequest;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentEventApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private static final String TARGET_TYPE_EMOJI = "EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI_REGISTRATION = "MEME_EMOJI_REGISTRATION";
  private static final String TARGET_TYPE_PROMOTION_REGISTRATION = "PROMOTION_REGISTRATION";

  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private final PaymentOutboundPortV1 paymentOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final MemeEmojiCommandOutboundPortV1 memeEmojiCommandOutboundPort;
  private final OrderOutboundPortV1 orderOutboundPort;
  private final PromotionCommandOutboundPortV1 promotionCommandOutboundPort;
  private final CartOutboundPortV1 cartOutboundPort;
  private final Clock clock;

  @Override public void recoverDueOutbox() { paymentOutboxProcessorService.recoverDueOutbox(); }

  /** 기존 단일 대상 outbox 소비자 조립 코드와의 호환용 생성자다. */
  public PaymentEventApplicationServiceImplV1(
      PaymentCommandServiceV1 paymentCommandService,
      PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService,
      PaymentOutboundPortV1 paymentOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      MemeEmojiCommandOutboundPortV1 memeEmojiCommandOutboundPort,
      OrderOutboundPortV1 orderOutboundPort,
      PromotionCommandOutboundPortV1 promotionCommandOutboundPort,
      Clock clock) {
    this(
        paymentCommandService,
        paymentOutboxProcessorService,
        paymentOutboundPort,
        paymentProviderGatewayService,
        emojiItemEntitlementCommandOutboundPort,
        emojiQueryOutboundPort,
        memeEmojiQueryOutboundPort,
        memeEmojiCommandOutboundPort,
        orderOutboundPort,
        promotionCommandOutboundPort,
        new NoopCartOutboundPort(),
        clock);
  }

  @Override
  public void publishToQueue(PublishPaymentOutboxToQueueRequest request) {
    // 1) 전달할 Outbox가 있는지 확인
    if (request.getOutboxIds() == null || request.getOutboxIds().isEmpty()) return;

    // 2) Outbox별로 후속 처리 큐에 전달
    for (String outboxId : request.getOutboxIds()) {
      paymentOutboxProcessorService.publishOneToQueue(outboxId);
    }
  }

  @Override
  public void consume(ConsumePaymentOutboxRequest request) {
    // 1) 이벤트별로 선점과 후속 처리를 수행
    for (ConsumePaymentOutboxEvent event : request.getEvents()) {
      consumeOne(event);
    }
  }

  private void consumeOne(ConsumePaymentOutboxEvent event) {
    // 1) 지원하는 결제 후속 이벤트인지 확인한다.
    EventType eventType = EventType.from(event.getEventType());
    if (eventType != EventType.PAYMENT_CONFIRMED
        && eventType != EventType.PAYMENT_REFUND_REQUESTED
        && eventType != EventType.ORDER_REFUND_COMPLETED) {
      return;
    }

    String outboxId = event.getOutboxId();

    // 2) Outbox를 선점하여 중복 소비를 방지한다.
    boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
    if (!claimed) return;

    try {
      // 3) 결제 확정 또는 환불에 필요한 도메인 처리를 완료한다.
      if (eventType == EventType.PAYMENT_CONFIRMED) {
        var lineOrder =
            "ORDER".equals(event.getTargetType())
                ? orderOutboundPort.getById(event.getOrderId())
                : null;
        if ("ORDER".equals(event.getTargetType())) {
          confirmLineOrder(event, lineOrder);
        }
        paymentCommandService.confirmAsync(event.getPaymentId(), outboxId);
        if (lineOrder != null) {
          List<ConfirmCartPaymentCommand.Item> cartItems =
              lineOrder.getLines().stream()
                  .filter(line -> line.cartItemId() != null && !line.cartItemId().isBlank())
                  .map(
                      line ->
                          new ConfirmCartPaymentCommand.Item(
                              line.cartItemId(),
                              line.targetType(),
                              line.targetId(),
                              line.quantity()))
                  .toList();
          if (!cartItems.isEmpty())
            cartOutboundPort.confirmPayment(
                ConfirmCartPaymentCommand.of(
                    event.getOrderId(), lineOrder.getOrderedSub(), cartItems));
        }
        confirmMemeEmojiRegistration(event);
        grantEmojiItemEntitlement(event);
      } else if (eventType == EventType.PAYMENT_REFUND_REQUESTED) {
        refund(event);
      } else {
        // 4) PG 취소가 끝난 이벤트로 프로모션과 주문 환불을 확정한다.
        cancelPromotionAfterRefund(event);
        orderOutboundPort.completeRefund(
            CompleteRefundOrderCommand.of(event.getOrderId(), event.getIdempotencyKey()));
      }
      // 5) 완료 상태 전이를 기록한다. Pipes가 DONE 이벤트를 독립된 알림 큐로 전달한다.
      // 결제 완료는 이메일, 주문 환불 완료는 취소·환불 이메일 한 통과 인앱 알림을 생성한다.
      paymentOutboxProcessorService.markDone(outboxId);

    } catch (RuntimeException e) {
      // 6) 후속 처리가 실패하면 Outbox를 재시도 가능한 상태로 되돌린다.
      paymentOutboxProcessorService.requeue(outboxId, e instanceof com.memecommerce.common.error.exception.BusinessException business
          ? business.getErrorCode() : "CONSUME_FAILED");
      throw e;
    }
  }

  private void confirmLineOrder(ConsumePaymentOutboxEvent event, OrderSnapshot order) {
    // 1) 주문 결제를 확정하고 주문 항목별 구매 권한 부여
    orderOutboundPort.completeLinePayment(event.getOrderId(), event.getIdempotencyKey());
    for (var line : order.getLines()) {
      grantEmojiItemEntitlement(
          new ConsumePaymentOutboxEvent(
              event.getOutboxId(),
              event.getEventType(),
              event.getPaymentId(),
              line.targetType(),
              line.targetId(),
              event.getOrderId(),
              order.getOrderedSub(),
              event.getIdempotencyKey() + "#" + line.targetType() + "#" + line.targetId()),
          true);
    }
  }

  private void confirmMemeEmojiRegistration(ConsumePaymentOutboxEvent event) {
    // 1) 밈 이모지 등록 결제인지 확인
    if (!TARGET_TYPE_MEME_EMOJI_REGISTRATION.equals(event.getTargetType())) return;

    // 2) 등록 결제를 확정
    memeEmojiCommandOutboundPort.confirmRegistrationPayment(
        ConfirmMemeEmojiRegistrationPaymentCommand.of(event.getTargetId()));
  }

  private void grantEmojiItemEntitlement(ConsumePaymentOutboxEvent event) {
    grantEmojiItemEntitlement(event, false);
  }

  private void grantEmojiItemEntitlement(ConsumePaymentOutboxEvent event, boolean orderLine) {
    // 1) 구매 권한을 부여할 대상인지 확인
    if (!TARGET_TYPE_EMOJI.equals(event.getTargetType())
        && !TARGET_TYPE_MEME_EMOJI.equals(event.getTargetType())) return;

    if (TARGET_TYPE_EMOJI.equals(event.getTargetType())) {
      // 2) 이모지 스냅샷으로 구매 권한 생성
      EmojiPackSnapshot snapshot = emojiQueryOutboundPort.getSnapshotById(event.getTargetId());
      grantPurchased(
          orderLine,
          GrantPurchasedEmojiItemEntitlementCommand.of(
              event.getOrderId(),
              event.getPaymentId(),
              event.getOrderedSub(),
              event.getTargetType(),
              event.getTargetId(),
              event.getIdempotencyKey(),
              snapshot.getPrimaryImageKey(),
              snapshot.getImageKeys(),
              snapshot.isDerivative(),
              snapshot.getName(),
              snapshot.getDescription()));
      return;
    }

    // 3) 밈 이모지와 원본 이모지 스냅샷으로 구매 권한 생성
    MemeEmojiPackSnapshot snapshot =
        memeEmojiQueryOutboundPort.getSnapshotById(event.getTargetId());
    EmojiPackSnapshot emojiSnapshot = emojiQueryOutboundPort.getSnapshotById(snapshot.getEmojiId());
    List<String> imageKeys = snapshot.getImageKeys();
    grantPurchased(
        orderLine,
        GrantPurchasedEmojiItemEntitlementCommand.of(
            event.getOrderId(),
            event.getPaymentId(),
            event.getOrderedSub(),
            event.getTargetType(),
            event.getTargetId(),
            event.getIdempotencyKey(),
            snapshot.getPrimaryImageKey(),
            imageKeys,
            emojiSnapshot.isDerivative(),
            snapshot.getName(),
            snapshot.getDescription()));
  }

  private void grantPurchased(
      boolean orderLine, GrantPurchasedEmojiItemEntitlementCommand command) {
    emojiItemEntitlementCommandOutboundPort.grantPurchasedItem(
        orderLine ? command.forOrderLine() : command);
  }

  private void refund(ConsumePaymentOutboxEvent event) {
    // 1) 환불 금액과 멱등성 키를 포함한 결제 스냅샷 조회
    RefundPaymentSnapshot snapshot =
        paymentOutboundPort.getRefundSnapshot(
            GetPaymentQuery.builder().targetItemId(event.getPaymentId()).build());

    // 2) 스냅샷으로 환불 요청 생성
    RefundPaymentCommand command =
        RefundPaymentCommand.of(
            snapshot.getOrderId(),
            snapshot.getTargetItemId(),
            snapshot.getPaymentKey(),
            snapshot.getRefundReason(),
            snapshot.getAmount(),
            null,
            snapshot.getIdempotencyKey(),
            snapshot.getProvider(),
            snapshot.getVer());

    // 3) 같은 멱등성 키로 PG 취소 요청
    RefundProviderResult providerResult =
        paymentProviderGatewayService.refund(
            RefundOrderProviderCommand.builder()
                .orderId(command.getOrderId())
                .paymentKey(command.getPaymentKeyId())
                .cancelReason(command.getCancelReason())
                .provider(command.getProvider())
                .cancelAmount(BigDecimal.valueOf(command.getCancelAmount()))
                .taxFreeAmount(command.getTaxFreeAmount())
                .idempotencyKey(command.getIdempotencyKey())
                .build());

    // 4) PG 취소 결과와 주문 환불 완료 이벤트를 함께 저장
    paymentCommandService.refund(
        RefundPaymentTxnCommand.from(command, providerResult, Instant.now(clock)));
    // 5) 구매 권한에 환불 상태 반영
    markEntitlementRefunded(event, command, snapshot.getOrderedSub());
  }

  /** Payment가 PG 환불 성공을 반영해 완료 outbox를 만든 뒤에만 프로모션을 취소한다. */
  private void cancelPromotionAfterRefund(ConsumePaymentOutboxEvent event) {
    // 1) 프로모션 등록 결제인지 확인한 뒤 프로모션 취소
    if (!TARGET_TYPE_PROMOTION_REGISTRATION.equals(event.getTargetType())) {
      return;
    }
    promotionCommandOutboundPort.cancelForRefund(
        CancelPromotionForRefundCommand.of(event.getTargetId()));
  }

  private void markEntitlementRefunded(
      ConsumePaymentOutboxEvent event, RefundPaymentCommand command, String orderedSub) {
    // 1) 주문 결제는 구매 대상 종류별로 환불 상태 반영
    if ("ORDER".equals(event.getTargetType())) {
      OrderSnapshot order = orderOutboundPort.getById(event.getOrderId());
      for (String type :
          order.getLines().stream().map(OrderSnapshot.Line::targetType).distinct().toList()) {
        if (!TARGET_TYPE_EMOJI.equals(type) && !TARGET_TYPE_MEME_EMOJI.equals(type)) continue;
        emojiItemEntitlementCommandOutboundPort.markRefundingItem(
            new MarkRefundingEmojiItemEntitlementCommand(
                event.getOrderId(),
                orderedSub,
                type,
                command.getIdempotencyKey(),
                command.getCancelReason()));
      }
      return;
    }
    // 2) 단일 대상 결제는 해당 구매 권한에 환불 상태 반영
    if (TARGET_TYPE_EMOJI.equals(event.getTargetType())) {
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new MarkRefundingEmojiItemEntitlementCommand(
              event.getOrderId(),
              orderedSub,
              event.getTargetType(),
              command.getIdempotencyKey(),
              command.getCancelReason()));
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(event.getTargetType())) {
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new MarkRefundingEmojiItemEntitlementCommand(
              event.getOrderId(),
              orderedSub,
              event.getTargetType(),
              command.getIdempotencyKey(),
              command.getCancelReason()));
    }
  }

  private static final class NoopCartOutboundPort implements CartOutboundPortV1 {
    @Override
    public List<CartSnapshot> getSnapshot(GetCartQuery query) {
      return List.of();
    }

    @Override
    public int getMyCartTotalCount(String sub) {
      return 0;
    }

    @Override
    public void confirmPayment(ConfirmCartPaymentCommand command) {}
  }
}
