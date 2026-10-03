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
public class SendProductDraftCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String productId;
  private final String productName;
  private final String ownerNickname;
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
  private SendProductDraftCommand(
      String recipientSub, String senderSub, String productId, String productName,
      String ownerNickname, NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType, NotificationChannel channel,
      NotificationSeverity severity, String title, String message,
      String templateCode, String dedupeKey, String metadataJson, String payloadJson) {
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.productId = productId;
    this.productName = productName;
    this.ownerNickname = ownerNickname;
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

  public static SendProductDraftCommand of(
      String recipientSub, String productId, String productName, String ownerNickname) {
    return SendProductDraftCommand.builder()
        .recipientSub(recipientSub)
        .senderSub("system")
        .productId(productId)
        .productName(productName)
        .ownerNickname(ownerNickname)
        .audienceType(NotificationAudienceType.USER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.NORMAL)
        .title("상품 초안이 등록되었습니다.")
        .message(String.format(
            "%s님의 '%s' 초안이 검토 대기 상태로 등록되었습니다.",
            ownerNickname, productName))
        .templateCode(NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED)
        .dedupeKey("product-draft-created:" + productId)
        .metadataJson(String.format(
            "{\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\"}",
            productId, productName, ownerNickname))
        .payloadJson(String.format(
            "{\"productId\":\"%s\",\"eventType\":\"%s\"}",
            productId, NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED))
        .build();
  }

  public static Notification toNotification(Instant now, SendProductDraftCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_PRODUCT,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_PRODUCT,
        command.getProductId(),
        NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED,
        NotificationConstants.CATEGORY_PRODUCT_DRAFT,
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
