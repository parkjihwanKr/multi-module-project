package com.memecommerce.emoji.item.entitlement.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;

public final class GrantPurchasedEmojiItemEntitlementCommand {
  private final String entitlementKey;
  public String getEntitlementKey() { return entitlementKey; }
  private final String orderId;
  private final String paymentId;
  private final String userSub;
  private final String itemType;
  private final String itemId;
  private final String idempotencyKey;
  private final String emojiItemCoverImageKey;
  private final List<String> emojiItemImageKeyList;
  private final Boolean isDerivative;
  private final String name;
  private final String description;

  private GrantPurchasedEmojiItemEntitlementCommand(String orderId, String paymentId, String userSub,
      String itemType, String itemId, String idempotencyKey, String emojiItemCoverImageKey,
      List<String> emojiItemImageKeyList, Boolean isDerivative, String name, String description, String entitlementKey) {
    this.entitlementKey = ValidationAssert.requireNonBlank("entitlementKey", entitlementKey);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.itemType = ValidationAssert.requireNonBlank("itemType", itemType);
    this.itemId = ValidationAssert.requireNonBlank("itemId", itemId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.emojiItemCoverImageKey = emojiItemCoverImageKey;
    this.emojiItemImageKeyList = emojiItemImageKeyList == null ? List.of() : List.copyOf(emojiItemImageKeyList);
    this.isDerivative = isDerivative;
    this.name = name;
    this.description = description;
  }

  public static GrantPurchasedEmojiItemEntitlementCommand of(String orderId, String paymentId,
      String userSub, String itemType, String itemId, String idempotencyKey,
      String emojiItemCoverImageKey, List<String> emojiItemImageKeyList) {
    return of(orderId, paymentId, userSub, itemType, itemId, idempotencyKey,
        emojiItemCoverImageKey, emojiItemImageKeyList, null, null, null);
  }

  public static GrantPurchasedEmojiItemEntitlementCommand of(String orderId, String paymentId,
      String userSub, String itemType, String itemId, String idempotencyKey,
      String emojiItemCoverImageKey, List<String> emojiItemImageKeyList, Boolean isDerivative,
      String name, String description) {
    return new GrantPurchasedEmojiItemEntitlementCommand(
        orderId, paymentId, userSub, itemType, itemId, idempotencyKey,
        emojiItemCoverImageKey, emojiItemImageKeyList, isDerivative, name, description, orderId);
  }

  public GrantPurchasedEmojiItemEntitlementCommand forOrderLine() {
    return new GrantPurchasedEmojiItemEntitlementCommand(orderId, paymentId, userSub, itemType, itemId,
        idempotencyKey, emojiItemCoverImageKey, emojiItemImageKeyList, isDerivative, name, description,
        orderId + "#" + itemType + "#" + itemId);
  }

  public String getOrderId() { return orderId; }
  public String getPaymentId() { return paymentId; }
  public String getUserSub() { return userSub; }
  public String getItemType() { return itemType; }
  public String getItemId() { return itemId; }
  public String getIdempotencyKey() { return idempotencyKey; }
  public String getEmojiItemCoverImageKey() { return emojiItemCoverImageKey; }
  public List<String> getEmojiItemImageKeyList() { return emojiItemImageKeyList; }
  public Boolean getIsDerivative() { return isDerivative; }
  public String getName() { return name; }
  public String getDescription() { return description; }
}
