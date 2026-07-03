package com.memecommerce.payment.app.event;

import com.memecommerce.emoji.entitlement.port.event.export.service.EmojiEntitlementEventOutboundPortV1;
import com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command.CreateRefundingEmojiEntitlementOutboxCommand;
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
import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementEventOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateRefundingMemeEmojiEntitlementOutboxCommand;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private static final String TARGET_TYPE_EMOJI = "EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";

  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private final PaymentOutboundPortV1 paymentOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final EmojiEntitlementEventOutboundPortV1 emojiEntitlementEventOutboundPort;
  private final MemeEmojiEntitlementEventOutboundPortV1 memeEmojiEntitlementEventOutboundPort;
  private final Clock clock;

  @Override
  public void publishToQueue(PublishPaymentOutboxToQueueRequest request) {
    if (request.getOutboxIds() == null || request.getOutboxIds().isEmpty()) return;

    for (String outboxId : request.getOutboxIds()) {
      paymentOutboxProcessorService.publishOneToQueue(outboxId);
    }
  }

  @Override
  public void consume(ConsumePaymentOutboxRequest request) {
    for (ConsumePaymentOutboxEvent event : request.getEvents()) {
      consumeOne(event);
    }
  }

  private void consumeOne(ConsumePaymentOutboxEvent event) {
    EventType eventType = EventType.from(event.getEventType());
    if (eventType != EventType.PAYMENT_CONFIRMED
        && eventType != EventType.PAYMENT_REFUND_REQUESTED) {
      return;
    }

    String outboxId = event.getOutboxId();

    boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
    if (!claimed) return;

    try {
      if (eventType == EventType.PAYMENT_CONFIRMED) {
        paymentCommandService.confirmAsync(event.getPaymentId(), outboxId);
      } else {
        refund(event);
      }
      paymentOutboxProcessorService.markDone(outboxId);

    } catch (PaymentCustomException | IllegalArgumentException | IllegalStateException e) {
      paymentOutboxProcessorService.requeue(outboxId);
      throw e;
    } catch (RuntimeException e) {
      paymentOutboxProcessorService.markFailed(outboxId);
      throw e;
    }
  }

  private void refund(ConsumePaymentOutboxEvent event) {
    RefundPaymentSnapshot snapshot =
        paymentOutboundPort.getRefundSnapshot(
            GetPaymentQuery.builder().targetItemId(event.getPaymentId()).build());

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

    paymentCommandService.refund(
        RefundPaymentTxnCommand.from(command, providerResult, Instant.now(clock)));
    markEntitlementRefunded(event, command, snapshot.getOrderedSub());
  }

  private void markEntitlementRefunded(
      ConsumePaymentOutboxEvent event, RefundPaymentCommand command, String orderedSub) {
    if (TARGET_TYPE_EMOJI.equals(event.getTargetType())) {
      emojiEntitlementEventOutboundPort.createRefundingOutbox(
          CreateRefundingEmojiEntitlementOutboxCommand.of(
              event.getOrderId(),
              command.getTargetItemId(),
              orderedSub,
              command.getCancelReason(),
              command.getIdempotencyKey()
          )
      );
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(event.getTargetType())) {
      memeEmojiEntitlementEventOutboundPort.createRefundingOutbox(
          CreateRefundingMemeEmojiEntitlementOutboxCommand.of(
              event.getOrderId(),
              command.getTargetItemId(),
              orderedSub,
              command.getCancelReason(),
              command.getIdempotencyKey()
          ));
    }
  }
}
