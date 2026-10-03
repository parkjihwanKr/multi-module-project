package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendOrderCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String orderId;
  private final String productId;
  private final NotificationAudienceType audienceType;
  private final NotificationAudienceType senderAudienceType;
  private final NotificationChannel channel;
  private final NotificationSeverity severity;
  private final String title;
  private final String message;
  private final String templateCode;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;

  @Builder
  private SendOrderCommand(
      String recipientSub,
      String senderSub,
      String orderId,
      String productId,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String title,
      String message,
      String templateCode,
      String dedupeKey,
      String metadataJson,
      String payloadJson){
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.orderId = orderId;
    this.productId = productId;
    this.audienceType = audienceType;
    this.senderAudienceType = senderAudienceType;
    this.channel = channel;
    this.severity = severity;
    this.title = title;
    this.message = message;
    this.templateCode = templateCode;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
  }

  public static SendOrderCommand of(){
    return SendOrderCommand.builder().build();
  }

  public static SendOrderCommand paymentFailure(
      String recipientSub,
      String orderId,
      String productId,
      String failureReason) {
    String safeReason =
        failureReason == null || failureReason.isBlank() ? "unknown" : failureReason;
    return SendOrderCommand.builder()
        .recipientSub(recipientSub)
        .senderSub("system")
        .orderId(orderId)
        .productId(productId)
        .audienceType(NotificationAudienceType.USER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.CRITICAL)
        .title("Order payment failure")
        .message("Order payment confirmation failed. Please contact support if payment was charged.")
        .templateCode(NotificationConstants.EVENT_TYPE_ORDER_PAYMENT_FAILURE)
        .dedupeKey("order-payment-failure:" + orderId)
        .metadataJson(String.format(
            "{\"orderId\":\"%s\",\"productId\":\"%s\",\"failureReason\":\"%s\"}",
            orderId,
            productId,
            jsonEscape(safeReason)))
        .payloadJson(String.format(
            "{\"orderId\":\"%s\",\"eventType\":\"%s\"}",
            orderId,
            NotificationConstants.EVENT_TYPE_ORDER_PAYMENT_FAILURE))
        .build();
  }

  public static Notification toNotification(Instant now, SendOrderCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_ORDER,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_ORDER,
        command.getOrderId(),
        NotificationConstants.EVENT_TYPE_ORDER_PAYMENT_FAILURE,
        NotificationConstants.CATEGORY_ORDER_PAYMENT,
        command.getAudienceType(),
        command.getSenderAudienceType(),
        command.getChannel(),
        command.getSeverity(),
        command.getRecipientSub(),
        command.getSenderSub(),
        command.getRecipientSub(),
        command.getTemplateCode(),
        command.getTitle(),
        command.getMessage(),
        command.getDedupeKey(),
        command.getMetadataJson(),
        command.getPayloadJson());
  }

  private static String jsonEscape(String value) {
    return value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
