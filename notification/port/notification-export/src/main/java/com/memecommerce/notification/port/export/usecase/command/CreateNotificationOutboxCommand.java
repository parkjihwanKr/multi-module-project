package com.memecommerce.notification.port.export.usecase.command;

import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateNotificationOutboxCommand {
  private final String sourceEventId;
  private final String sourceDomain;
  private final String sourceAggregateType;
  private final String sourceAggregateId;
  private final String eventType;
  private final String category;
  private final NotificationAudienceType audienceType;
  private final NotificationAudienceType senderAudienceType;
  private final NotificationChannel channel;
  private final NotificationSeverity severity;
  private final String targetKey;
  private final String senderKey;
  private final String channelTarget;
  private final String templateCode;
  private final String title;
  private final String message;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;
  private final String idempotencyKey;

  @Builder
  private CreateNotificationOutboxCommand(
      String sourceEventId,
      String sourceDomain,
      String sourceAggregateType,
      String sourceAggregateId,
      String eventType,
      String category,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String targetKey,
      String senderKey,
      String channelTarget,
      String templateCode,
      String title,
      String message,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      String idempotencyKey) {
    this.sourceEventId = sourceEventId;
    this.sourceDomain = sourceDomain;
    this.sourceAggregateType = sourceAggregateType;
    this.sourceAggregateId = sourceAggregateId;
    this.eventType = eventType;
    this.category = category;
    this.audienceType = audienceType;
    this.senderAudienceType = senderAudienceType;
    this.channel = channel;
    this.severity = severity;
    this.targetKey = targetKey;
    this.senderKey = senderKey;
    this.channelTarget = channelTarget;
    this.templateCode = templateCode;
    this.title = title;
    this.message = message;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
    this.idempotencyKey = idempotencyKey;
  }

  public static CreateNotificationOutboxCommand of(
      String sourceDomain,
      String sourceAggregateType,
      String sourceAggregateId,
      String eventType,
      String category,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String targetKey,
      String senderKey,
      String channelTarget,
      String templateCode,
      String title,
      String message,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      String idempotencyKey) {
    return CreateNotificationOutboxCommand.builder()
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(eventType)
        .category(category)
        .audienceType(audienceType)
        .senderAudienceType(senderAudienceType)
        .channel(channel)
        .severity(severity)
        .targetKey(targetKey)
        .senderKey(senderKey)
        .channelTarget(channelTarget)
        .templateCode(templateCode)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .idempotencyKey(idempotencyKey)
        .build();
  }

  public static CreateNotificationOutboxCommand promotionSchedule(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId,
      boolean started) {
    String eventType = started ? "PROMOTION_STARTED" : "PROMOTION_ENDED";
    String title = started ? "프로모션이 시작되었습니다." : "프로모션이 종료되었습니다.";
    String message =
        started
            ? "등록한 프로모션이 시작되었습니다."
            : "등록한 프로모션이 종료되었습니다.";
    String idempotencyKey = eventType.toLowerCase() + ":" + promotionId;
    String metadataJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\"}",
        promotionId, targetType, targetId);
    String payloadJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"eventType\":\"%s\"}",
        promotionId, targetType, targetId, eventType);

    return of(
        "promotion",
        "Promotion",
        promotionId,
        eventType,
        "PROMOTION_SCHEDULE",
        NotificationAudienceType.OWNER,
        NotificationAudienceType.SYSTEM,
        NotificationChannel.IN_APP,
        NotificationSeverity.NORMAL,
        recipientSub,
        "system",
        recipientSub,
        eventType,
        title,
        message,
        idempotencyKey,
        metadataJson,
        payloadJson,
        idempotencyKey);
  }

  public static CreateNotificationOutboxCommand promotionDraftCreatedForAdmin(
      String adminTargetKey,
      String ownerSub,
      String promotionId,
      String targetType,
      String targetId) {
    String eventType = "PROMOTION_DRAFT_CREATED";
    String idempotencyKey = eventType.toLowerCase() + ":" + promotionId;
    String metadataJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"ownerSub\":\"%s\"}",
        promotionId, targetType, targetId, jsonEscape(ownerSub));
    String payloadJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"eventType\":\"%s\"}",
        promotionId, targetType, targetId, eventType);

    return of(
        "promotion",
        "Promotion",
        promotionId,
        eventType,
        "PROMOTION_DRAFT",
        NotificationAudienceType.ADMIN,
        NotificationAudienceType.USER,
        NotificationChannel.IN_APP,
        NotificationSeverity.NORMAL,
        adminTargetKey,
        ownerSub,
        adminTargetKey,
        eventType,
        "프로모션 초안이 등록되었습니다.",
        "검토가 필요한 프로모션 초안이 등록되었습니다.",
        idempotencyKey,
        metadataJson,
        payloadJson,
        idempotencyKey);
  }

  public static CreateNotificationOutboxCommand promotionDraftApproved(
      String recipientSub,
      String promotionId,
      String targetType,
      String targetId) {
    String eventType = "PROMOTION_DRAFT_APPROVED";
    String idempotencyKey = eventType.toLowerCase() + ":" + promotionId;
    String metadataJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\"}",
        promotionId, targetType, targetId);
    String payloadJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"eventType\":\"%s\"}",
        promotionId, targetType, targetId, eventType);

    return of(
        "promotion",
        "Promotion",
        promotionId,
        eventType,
        "PROMOTION_DRAFT",
        NotificationAudienceType.OWNER,
        NotificationAudienceType.ADMIN,
        NotificationChannel.IN_APP,
        NotificationSeverity.NORMAL,
        recipientSub,
        "admin",
        recipientSub,
        eventType,
        "프로모션 초안이 승인되었습니다.",
        "관리자가 프로모션 초안을 승인했습니다.",
        idempotencyKey,
        metadataJson,
        payloadJson,
        idempotencyKey);
  }

  public static CreateNotificationOutboxCommand promotionRefundRequestedForAdmin(
      String adminTargetKey,
      String requesterSub,
      String promotionId,
      String targetType,
      String targetId,
      String refundReason) {
    String eventType = "PROMOTION_REFUND_REQUESTED";
    String idempotencyKey = eventType.toLowerCase() + ":" + promotionId;
    String safeReason = refundReason == null || refundReason.isBlank() ? "unknown" : refundReason;
    String metadataJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"requesterSub\":\"%s\",\"refundReason\":\"%s\"}",
        promotionId, targetType, targetId, jsonEscape(requesterSub), jsonEscape(safeReason));
    String payloadJson = String.format(
        "{\"promotionId\":\"%s\",\"targetType\":\"%s\",\"targetId\":\"%s\",\"eventType\":\"%s\"}",
        promotionId, targetType, targetId, eventType);

    return of(
        "promotion",
        "Promotion",
        promotionId,
        eventType,
        "PROMOTION_REFUND",
        NotificationAudienceType.ADMIN,
        NotificationAudienceType.USER,
        NotificationChannel.IN_APP,
        NotificationSeverity.HIGH,
        adminTargetKey,
        requesterSub,
        adminTargetKey,
        eventType,
        "프로모션 환불 요청이 발생했습니다.",
        "관리자 확인이 필요한 프로모션 환불 요청이 발생했습니다.",
        idempotencyKey,
        metadataJson,
        payloadJson,
        idempotencyKey);
  }

  public static CreateNotificationOutboxCommand productStatus(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname,
      String eventType,
      String category,
      String title,
      String message) {
    String dedupeKey = eventType.toLowerCase() + ":" + productId;
    String metadataJson = String.format(
        "{\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\",\"eventType\":\"%s\"}",
        jsonEscape(productId), jsonEscape(productName), jsonEscape(ownerNickname), eventType);
    String payloadJson = String.format(
        "{\"productId\":\"%s\",\"eventType\":\"%s\"}",
        jsonEscape(productId), eventType);

    return of(
        "product",
        "Product",
        productId,
        eventType,
        category,
        NotificationAudienceType.USER,
        NotificationAudienceType.SYSTEM,
        NotificationChannel.IN_APP,
        NotificationSeverity.NORMAL,
        recipientSub,
        senderSub,
        recipientSub,
        eventType,
        title,
        message,
        dedupeKey,
        metadataJson,
        payloadJson,
        dedupeKey);
  }

  public static CreateNotificationOutboxCommand approve(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return productStatus(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        "PRODUCT_APPROVED",
        "PRODUCT_STATUS",
        "Product approved",
        ownerNickname + "'s product '" + productName + "' was approved.");
  }

  public static CreateNotificationOutboxCommand reject(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return productStatus(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        "PRODUCT_REJECTED",
        "PRODUCT_STATUS",
        "Product rejected",
        ownerNickname + "'s product '" + productName + "' was rejected.");
  }

  public static CreateNotificationOutboxCommand productDraftCreated(
      String recipientSub,
      String productId,
      String productName,
      String ownerNickname) {
    String eventType = "PRODUCT_DRAFT_CREATED";
    String dedupeKey = "product-draft-created:" + productId;
    String metadataJson = String.format(
        "{\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\"}",
        jsonEscape(productId), jsonEscape(productName), jsonEscape(ownerNickname));
    String payloadJson = String.format(
        "{\"productId\":\"%s\",\"eventType\":\"%s\"}",
        jsonEscape(productId), eventType);

    return of(
        "product",
        "Product",
        productId,
        eventType,
        "PRODUCT_DRAFT",
        NotificationAudienceType.USER,
        NotificationAudienceType.SYSTEM,
        NotificationChannel.IN_APP,
        NotificationSeverity.NORMAL,
        recipientSub,
        "system",
        recipientSub,
        eventType,
        "Product draft created",
        ownerNickname + "'s product '" + productName + "' draft was registered for review.",
        dedupeKey,
        metadataJson,
        payloadJson,
        dedupeKey);
  }

  private static String jsonEscape(String value) {
    if (value == null) return "";
    return value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
