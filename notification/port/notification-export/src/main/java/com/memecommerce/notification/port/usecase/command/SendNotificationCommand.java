package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import java.time.Instant;

@lombok.Getter
public final class SendNotificationCommand {
   private final String sourceDomain;
   private final String sourceAggregateType;
   private final String sourceAggregateId;
   private final String eventType;
   private final String category;
   private final NotificationAudienceType audienceType;
   private final NotificationAudienceType senderAudienceType;
   private final NotificationChannel channel;
   private final NotificationSeverity severity;
   private final String recipientSub;
   private final String senderSub;
   private final String templateCode;
   private final String title;
   private final String message;
   private final String dedupeKey;
   private final String metadataJson;
   private final String payloadJson;

   @lombok.Builder
   private SendNotificationCommand(String sourceDomain, String sourceAggregateType, String sourceAggregateId, String eventType, String category, NotificationAudienceType audienceType, NotificationAudienceType senderAudienceType, NotificationChannel channel, NotificationSeverity severity, String recipientSub, String senderSub, String templateCode, String title, String message, String dedupeKey, String metadataJson, String payloadJson) {
      this.sourceDomain = requireText("sourceDomain", sourceDomain);
      this.sourceAggregateType = requireText("sourceAggregateType", sourceAggregateType);
      this.sourceAggregateId = requireText("sourceAggregateId", sourceAggregateId);
      this.eventType = requireText("eventType", eventType);
      this.category = requireText("category", category);
      this.audienceType = (NotificationAudienceType)requireNonNull("audienceType", audienceType);
      this.senderAudienceType = (NotificationAudienceType)requireNonNull("senderAudienceType", senderAudienceType);
      this.channel = (NotificationChannel)requireNonNull("channel", channel);
      this.severity = (NotificationSeverity)requireNonNull("severity", severity);
      this.recipientSub = requireText("recipientSub", recipientSub);
      this.senderSub = requireText("senderSub", senderSub);
      this.templateCode = requireText("templateCode", templateCode);
      this.title = requireText("title", title);
      this.message = requireText("message", message);
      this.dedupeKey = requireText("dedupeKey", dedupeKey);
      this.metadataJson = metadataJson;
      this.payloadJson = payloadJson;
   }

   public static Notification toNotification(Instant now, SendNotificationCommand command) {
      return NotificationFactory.of(now, command.sourceDomain, command.sourceAggregateType, command.sourceAggregateId, command.eventType, command.category, command.audienceType, command.senderAudienceType, command.channel, command.severity, command.recipientSub, command.senderSub, command.recipientSub, command.templateCode, command.title, command.message, command.dedupeKey, command.metadataJson, command.payloadJson);
   }

   private static String requireText(String fieldName, String value) {
      if (value != null && !value.isBlank()) {
         return value;
      } else {
         throw new IllegalArgumentException(fieldName + " must not be blank");
      }
   }

   private static Object requireNonNull(String fieldName, Object value) {
      if (value == null) {
         throw new IllegalArgumentException(fieldName + " must not be null");
      } else {
         return value;
      }
   }


  public static class SendNotificationCommandBuilder {
    public SendNotificationCommandBuilder audienceType(String value) { return audienceType(NotificationAudienceType.valueOf(value)); }
    public SendNotificationCommandBuilder audienceType(NotificationAudienceType value) { this.audienceType = value; return this; }
    public SendNotificationCommandBuilder senderAudienceType(String value) { return senderAudienceType(NotificationAudienceType.valueOf(value)); }
    public SendNotificationCommandBuilder senderAudienceType(NotificationAudienceType value) { this.senderAudienceType = value; return this; }
    public SendNotificationCommandBuilder channel(String value) { return channel(NotificationChannel.valueOf(value)); }
    public SendNotificationCommandBuilder channel(NotificationChannel value) { this.channel = value; return this; }
    public SendNotificationCommandBuilder severity(String value) { return severity(NotificationSeverity.valueOf(value)); }
    public SendNotificationCommandBuilder severity(NotificationSeverity value) { this.severity = value; return this; }
  }
}
