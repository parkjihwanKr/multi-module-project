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
public class SendProductStatusCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String productId;
  private final String productName;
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
  private SendProductStatusCommand(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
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
    this.productId = productId;
    this.productName = productName;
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

  public static SendProductStatusCommand approved(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return of(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        NotificationConstants.EVENT_TYPE_PRODUCT_APPROVED,
        NotificationConstants.CATEGORY_PRODUCT_STATUS,
        "Product approved",
        ownerNickname + "'s product '" + productName + "' was approved.");
  }

  public static SendProductStatusCommand rejected(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return of(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        NotificationConstants.EVENT_TYPE_PRODUCT_REJECTED,
        NotificationConstants.CATEGORY_PRODUCT_STATUS,
        "Product rejected",
        ownerNickname + "'s product '" + productName + "' was rejected.");
  }

  public static SendProductStatusCommand softDeleted(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return of(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        NotificationConstants.EVENT_TYPE_PRODUCT_SOFT_DELETED,
        NotificationConstants.CATEGORY_PRODUCT_STATUS,
        "Product hidden",
        ownerNickname + "'s product '" + productName + "' was hidden.");
  }

  public static SendProductStatusCommand restored(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname) {
    return of(
        recipientSub,
        senderSub,
        productId,
        productName,
        ownerNickname,
        NotificationConstants.EVENT_TYPE_PRODUCT_RESTORED,
        NotificationConstants.CATEGORY_PRODUCT_STATUS,
        "Product restored",
        ownerNickname + "'s product '" + productName + "' was restored.");
  }

  private static SendProductStatusCommand of(
      String recipientSub,
      String senderSub,
      String productId,
      String productName,
      String ownerNickname,
      String eventType,
      String category,
      String title,
      String message) {
    return SendProductStatusCommand.builder()
        .recipientSub(recipientSub)
        .senderSub(senderSub)
        .productId(productId)
        .productName(productName)
        .ownerNickname(ownerNickname)
        .eventType(eventType)
        .category(category)
        .audienceType(NotificationAudienceType.USER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.NORMAL)
        .title(title)
        .message(message)
        .templateCode(eventType)
        .dedupeKey(eventType.toLowerCase() + ":" + productId)
        .metadataJson(
            String.format(
                "{\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\",\"eventType\":\"%s\"}",
                productId, productName, ownerNickname, eventType))
        .payloadJson(
            String.format(
                "{\"productId\":\"%s\",\"eventType\":\"%s\"}",
                productId, eventType))
        .build();
  }

  public static Notification toNotification(Instant now, SendProductStatusCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_PRODUCT,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_PRODUCT,
        command.getProductId(),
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
}
