package com.memecommerce.emoji.item.entitlement.port;

public interface EmojiItemEntitlementQueryOutboundPortV1 {
  boolean isOwned(String entitlementId, String userSub, String itemType, String itemId);
}
