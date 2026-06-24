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
public class SendPromotionCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String promotionId;
  private final String targetType;
  private final String targetId;
  private final String targetName;
  private final String ownerNickname;
  private final String eventType;
  private final String category;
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
  private SendPromotionCommand(
      String recipientSub,
      String senderSub,
      String promotionId,
      String targetType,
      String targetId,
      String targetName,
      String ownerNickname,
      String eventType,
      String category,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String title,
      String message,
      String templateCode,
      String dedupeKey,
      String metadataJson,
      String payloadJson) {
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.promotionId = promotionId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetName = targetName;
    this.ownerNickname = ownerNickname;
    this.eventType = eventType;
    this.category = category;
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

  public static SendPromotionCommand paymentCompensationRequired(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId,
      String failureReason) {
    String safeReason =
        failureReason == null || failureReason.isBlank() ? "unknown" : failureReason;
    return SendPromotionCommand.builder()
        .recipientSub(recipientSub)
        .senderSub("system")
        .promotionId(promotionId)
        .targetType(targetType)
        .targetId(targetId)
        .eventType(NotificationConstants.EVENT_TYPE_PROMOTION_PAYMENT_COMPENSATION_REQUIRED)
        .category(NotificationConstants.CATEGORY_PROMOTION_PAYMENT)
        .audienceType(NotificationAudienceType.USER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.CRITICAL)
        .title("Promotion payment compensation required")
        .message("Promotion payment compensation failed. Manual recovery is required.")
        .templateCode(NotificationConstants.EVENT_TYPE_PROMOTION_PAYMENT_COMPENSATION_REQUIRED)
        .dedupeKey("promotion-payment-compensation-required:" + promotionId)
        .metadataJson(String.format(
            "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"failureReason\":\"%s\"}",
            promotionId, targetType, targetId, jsonEscape(safeReason)))
        .payloadJson(String.format(
            "{\"promotionId\":\"%s\",\"eventType\":\"%s\"}",
            promotionId,
            NotificationConstants.EVENT_TYPE_PROMOTION_PAYMENT_COMPENSATION_REQUIRED))
        .build();
  }

  public static SendPromotionCommand started(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId,
      String targetName) {
    return scheduleNotification(
        recipientSub,
        promotionId,
        targetType,
        targetId,
        targetName,
        NotificationConstants.EVENT_TYPE_PROMOTION_STARTED,
        "프로모션이 시작되었습니다.",
        "'" + targetName + "' 대상의 프로모션이 시작되었습니다.");
  }

  public static SendPromotionCommand ended(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId,
      String targetName) {
    return scheduleNotification(
        recipientSub,
        promotionId,
        targetType,
        targetId,
        targetName,
        NotificationConstants.EVENT_TYPE_PROMOTION_ENDED,
        "프로모션이 종료되었습니다.",
        "'" + targetName + "' 대상의 프로모션이 종료되었습니다.");
  }

  private static SendPromotionCommand scheduleNotification(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId,
      String targetName,
      String eventType,
      String title,
      String message) {
    return SendPromotionCommand.builder()
        .recipientSub(recipientSub)
        .senderSub("system")
        .promotionId(promotionId)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .eventType(eventType)
        .category(NotificationConstants.CATEGORY_PROMOTION_SCHEDULE)
        .audienceType(NotificationAudienceType.OWNER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.NORMAL)
        .title(title)
        .message(message)
        .templateCode(eventType)
        .dedupeKey(eventType.toLowerCase() + ":" + promotionId)
        .metadataJson(String.format(
            "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"targetName\":\"%s\"}",
            promotionId, targetType, targetId, jsonEscape(targetName)))
        .payloadJson(String.format(
            "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"eventType\":\"%s\"}",
            promotionId, targetType, targetId, eventType))
        .build();
  }

  public static Notification toNotification(Instant now, SendPromotionCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_PROMOTION,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_PROMOTION,
        command.getPromotionId(),
        command.getEventType(),
        command.getCategory(),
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
