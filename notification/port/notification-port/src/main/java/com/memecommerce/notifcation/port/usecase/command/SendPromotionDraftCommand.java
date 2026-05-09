package com.memecommerce.notifcation.port.usecase.command;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.notifcation.domain.entity.NotificationChannel;
import com.memecommerce.notifcation.domain.entity.NotificationSeverity;
import com.memecommerce.notifcation.domain.factory.NotificationFactory;
import com.memecommerce.notifcation.port.usecase.constants.NotificationConstants;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendPromotionDraftCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String promotionId;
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
  private SendPromotionDraftCommand(
      String recipientSub,
      String senderSub,
      String promotionId,
      String productId,
      String productName,
      String ownerNickname,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String title,
      String message,
      String templateCode,
      String dedupeKey,
      String metadataJson,
      String payloadJson
  ) {
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.promotionId = promotionId;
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

  public static SendPromotionDraftCommand of(
      String recipientSub,
      String promotionId,
      String productId,
      String productName,
      String ownerNickname
  ) {
    return SendPromotionDraftCommand.builder()
        .recipientSub(recipientSub)
        .senderSub("system")
        .promotionId(promotionId)
        .productId(productId)
        .productName(productName)
        .ownerNickname(ownerNickname)
        .audienceType(NotificationAudienceType.USER)
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.NORMAL)
        .title("프로모션 초안이 등록되었습니다.")
        .message(String.format(
            "%s님의 '%s' 프로모션 초안이 검토 대기 상태로 등록되었습니다.",
            ownerNickname,
            productName))
        .templateCode(NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED)
        .dedupeKey("promotion-draft-created:" + promotionId)
        .metadataJson(String.format(
            "{\"promotionId\":\"%s\",\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\"}",
            promotionId,
            productId,
            productName,
            ownerNickname))
        .payloadJson(String.format(
            "{\"promotionId\":\"%s\",\"productId\":\"%s\",\"eventType\":\"%s\"}",
            promotionId,
            productId,
            NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED))
        .build();
  }

  public static Notification toNotification(Instant now, SendPromotionDraftCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_PROMOTION,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_PROMOTION,
        command.getPromotionId(),
        NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED,
        NotificationConstants.CATEGORY_PROMOTION_DRAFT,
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
