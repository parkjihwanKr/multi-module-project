package com.memecommerce.notification.port.usecase.constants;

import com.memecommerce.notification.domain.factory.NotificationFactory;
import java.util.Locale;

public class NotificationConstants {
   public static final String EVENT_DOMAIN_NOTIFICATION = "NOTIFICATION";
   public static final String EVENT_DOMAIN_MEME_EMOJI = "MEME_EMOJI";
   public static final String EVENT_DOMAIN_PRODUCT = "PRODUCT";
   public static final String EVENT_DOMAIN_PROMOTION = "PROMOTION";
   public static final String EVENT_DOMAIN_ORDER = "ORDER";
   public static final String EVENT_DOMAIN_EMOJI = "EMOJI";
   public static final String SOURCE_DOMAIN_NOTIFICATION = "notification";
   public static final String SOURCE_AGGREGATE_TYPE_BROADCAST = "BroadcastNotification";
   public static final String EVENT_TYPE_NOTIFICATION_BROADCAST_REQUESTED = eventType("NOTIFICATION", "BROADCAST_REQUESTED");
   public static final String CATEGORY_NOTIFICATION_BROADCAST = "NOTIFICATION_BROADCAST";
   public static final String SOURCE_DOMAIN_MEME_EMOJI = "meme-emoji";
   public static final String SOURCE_AGGREGATE_TYPE_MEME_EMOJI = "MemeEmoji";
   public static final String EVENT_TYPE_MEME_EMOJI_COMMISSION_REQUESTED = eventType("MEME_EMOJI", "COMMISSION_REQUESTED");
   public static final String CATEGORY_MEME_EMOJI_COMMISSION = "MEME_EMOJI_COMMISSION";
   public static final String SOURCE_DOMAIN_PRODUCT = "product";
   public static final String SOURCE_AGGREGATE_TYPE_PRODUCT = "Product";
   public static final String EVENT_TYPE_PRODUCT_DRAFT_CREATED = eventType("PRODUCT", "DRAFT_CREATED");
   public static final String CATEGORY_PRODUCT_DRAFT = "PRODUCT_DRAFT";
   public static final String EVENT_TYPE_PRODUCT_APPROVED = eventType("PRODUCT", "APPROVED");
   public static final String EVENT_TYPE_PRODUCT_REJECTED = eventType("PRODUCT", "REJECTED");
   public static final String EVENT_TYPE_PRODUCT_SOFT_DELETED = eventType("PRODUCT", "SOFT_DELETED");
   public static final String EVENT_TYPE_PRODUCT_RESTORED = eventType("PRODUCT", "RESTORED");
   public static final String CATEGORY_PRODUCT_STATUS = "PRODUCT_STATUS";
   public static final String SOURCE_DOMAIN_PROMOTION = "promotion";
   public static final String SOURCE_AGGREGATE_TYPE_PROMOTION = "Promotion";
   public static final String EVENT_TYPE_PROMOTION_DRAFT_CREATED = eventType("PROMOTION", "DRAFT_CREATED");
   public static final String CATEGORY_PROMOTION_DRAFT = "PROMOTION_DRAFT";
   public static final String EVENT_TYPE_PROMOTION_PAYMENT_COMPENSATION_REQUIRED = eventType("PROMOTION", "PAYMENT_COMPENSATION_REQUIRED");
   public static final String CATEGORY_PROMOTION_PAYMENT = "PROMOTION_PAYMENT";
   public static final String EVENT_TYPE_PROMOTION_STARTED = eventType("PROMOTION", "STARTED");
   public static final String EVENT_TYPE_PROMOTION_ENDED = eventType("PROMOTION", "ENDED");
   public static final String CATEGORY_PROMOTION_SCHEDULE = "PROMOTION_SCHEDULE";
   public static final String SOURCE_DOMAIN_ORDER = "order";
   public static final String SOURCE_AGGREGATE_TYPE_ORDER = "Order";
   public static final String EVENT_TYPE_ORDER_PAYMENT_FAILURE = eventType("ORDER", "PAYMENT_FAILURE");
   public static final String CATEGORY_ORDER_PAYMENT = "ORDER_PAYMENT";
   public static final String SOURCE_DOMAIN_EMOJI = "emoji";
   public static final String SOURCE_AGGREGATE_TYPE_EMOJI_PACK = "EmojiPack";
   public static final String EVENT_TYPE_EMOJI_PACK_APPROVED = eventType("EMOJI", "PACK_APPROVED");
   public static final String EVENT_TYPE_EMOJI_PACK_REJECTED = eventType("EMOJI", "PACK_REJECTED");
   public static final String CATEGORY_EMOJI_PACK_REVIEW = "EMOJI_PACK_REVIEW";
   public static final String EVENT_TYPE_EMOJI_DRAFT_CREATED = eventType("EMOJI", "DRAFT_CREATED");
   public static final String CATEGORY_EMOJI_DRAFT = "EMOJI_DRAFT";
   public static final String SOURCE_DOMAIN_FILE = "file";
   public static final String SOURCE_AGGREGATE_TYPE_ROLE_PROOF_FILES = "RoleProofFiles";
   public static final String EVENT_TYPE_ROLE_PROOF_FILES_REPLACED = eventType("FILE", "ROLE_PROOF_FILES_REPLACED");
   public static final String CATEGORY_ROLE_PROOF_FILES = "ROLE_PROOF_FILES";
   public static final String EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED = eventType("MEME_EMOJI", "FINALS_SUBMITTED");
   public static final String CATEGORY_MEME_EMOJI_FINALS = "MEME_EMOJI_FINALS";

   private NotificationConstants() {
   }

   public static String eventType(String domain, String specialMethod) {
      String var10000 = normalizeToken(domain);
      String value = var10000 + "_" + normalizeToken(specialMethod);
      return NotificationFactory.normalizeEventType(value);
   }

   private static String normalizeToken(String value) {
      if (value != null && !value.isBlank()) {
         return value.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
      } else {
         throw new IllegalArgumentException("eventType token must not be blank");
      }
   }
}
