package com.memecommerce.payment.app.event;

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
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private static final String TARGET_TYPE_EMOJI = "EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";

  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private final PaymentOutboundPortV1 paymentOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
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
        grantEmojiItemEntitlement(event);
      } else {
        refund(event);
      }
      paymentOutboxProcessorService.markDone(outboxId);

    } catch (PaymentCustomException | IllegalArgumentException | IllegalStateException | DynamoDbException e) {
      paymentOutboxProcessorService.requeue(outboxId);
      throw e;
    } catch (RuntimeException e) {
      paymentOutboxProcessorService.markFailed(outboxId);
      throw e;
    }
  }

  private void grantEmojiItemEntitlement(ConsumePaymentOutboxEvent event) {
    if (!TARGET_TYPE_EMOJI.equals(event.getTargetType())
        && !TARGET_TYPE_MEME_EMOJI.equals(event.getTargetType())) return;

    if (TARGET_TYPE_EMOJI.equals(event.getTargetType())) {
      EmojiPackSnapshot snapshot = emojiQueryOutboundPort.getSnapshotById(event.getTargetId());
      emojiItemEntitlementCommandOutboundPort.grantPurchasedItem(
          GrantPurchasedEmojiItemEntitlementCommand.of(
              event.getOrderId(), event.getPaymentId(), event.getOrderedSub(), event.getTargetType(),
              event.getTargetId(), event.getIdempotencyKey(), snapshot.getPrimaryImageKey(), snapshot.getImageKeys(),
              snapshot.isDerivative(), snapshot.getName(), snapshot.getDescription()));
      return;
    }

    MemeEmojiPackSnapshot snapshot = memeEmojiQueryOutboundPort.getSnapshotById(event.getTargetId());
    EmojiPackSnapshot emojiSnapshot = emojiQueryOutboundPort.getSnapshotById(snapshot.getEmojiId());
    List<String> imageKeys = snapshot.getMemeEmojiImageRefs().stream()
        .map(image -> image.getKey())
        .filter(key -> key != null && !key.isBlank())
        .toList();
    emojiItemEntitlementCommandOutboundPort.grantPurchasedItem(
        GrantPurchasedEmojiItemEntitlementCommand.of(
            event.getOrderId(), event.getPaymentId(), event.getOrderedSub(), event.getTargetType(),
            event.getTargetId(), event.getIdempotencyKey(), snapshot.getPrimaryImageKey(), imageKeys,
            emojiSnapshot.isDerivative(), snapshot.getName(), snapshot.getDescription()));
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
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand(
              event.getOrderId(), orderedSub, event.getTargetType(), command.getIdempotencyKey(), command.getCancelReason()));
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(event.getTargetType())) {
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand(
              event.getOrderId(), orderedSub, event.getTargetType(), command.getIdempotencyKey(), command.getCancelReason()));
    }
  }
}
