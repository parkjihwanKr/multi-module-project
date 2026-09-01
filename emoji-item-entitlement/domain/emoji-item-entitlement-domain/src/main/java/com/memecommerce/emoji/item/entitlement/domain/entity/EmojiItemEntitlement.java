package com.memecommerce.emoji.item.entitlement.domain.entity;

import java.time.Instant;
import java.util.List;

public final class EmojiItemEntitlement {
  public static final String USER_SUB_KEY_DELIMITER = "#";

  private final String id;
  private final String userSub;

  // EMOJI / MEME_EMOJI
  private final EmojiItemEntitlementType itemType;
  private final String itemId;
  private final String entitlementId;

  private final String orderId;
  private final String paymentId;

  // OWNED / REFUNDING / REFUNDED / REVOKED
  private final EmojiItemEntitlementStatus status;
  private final String name;
  private final String description;
  private final String primaryImageKey;
  private final String emojiItemCoverImageKey;
  private final List<String> emojiItemImageKeyList;
  private final Boolean isDerivative;
  private final String ownerSub;
  private final String ownerNickname;

  private final Instant purchasedAt;
  private final Instant refundRequestedAt;
  private final Instant refundedAt;

  private final String purchaseIdempotencyKey;
  private final String refundIdempotencyKey;

  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private EmojiItemEntitlement(String id, String userSub, EmojiItemEntitlementType itemType,
      String itemId, String entitlementId, String orderId, String paymentId,
      EmojiItemEntitlementStatus status, String name, String description, String primaryImageKey,
      String emojiItemCoverImageKey, List<String> emojiItemImageKeyList,
      Boolean isDerivative, String ownerSub, String ownerNickname, Instant purchasedAt, Instant refundRequestedAt,
      Instant refundedAt, String purchaseIdempotencyKey, String refundIdempotencyKey,
      Instant createdAt, Instant updatedAt, Long ver) {
    this.id = id;
    this.userSub = userSub;
    this.itemType = itemType;
    this.itemId = itemId;
    this.entitlementId = entitlementId;
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.status = status;
    this.name = name;
    this.description = description;
    this.primaryImageKey = primaryImageKey;
    this.emojiItemCoverImageKey = emojiItemCoverImageKey;
    this.emojiItemImageKeyList = emojiItemImageKeyList == null ? List.of() : List.copyOf(emojiItemImageKeyList);
    this.isDerivative = isDerivative;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
    this.purchasedAt = purchasedAt;
    this.refundRequestedAt = refundRequestedAt;
    this.refundedAt = refundedAt;
    this.purchaseIdempotencyKey = purchaseIdempotencyKey;
    this.refundIdempotencyKey = refundIdempotencyKey;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  public static String userSubStatusOf(String userSub, EmojiItemEntitlementStatus status) {
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub는 필수입니다.");
    }
    if (status == null) {
      throw new IllegalArgumentException("status는 필수입니다.");
    }
    return userSub.trim() + USER_SUB_KEY_DELIMITER + status.getCode();
  }

  public static String userSubStatusTypeOf(
      String userSub,
      EmojiItemEntitlementStatus status,
      EmojiItemEntitlementType itemType) {
    if (itemType == null) {
      throw new IllegalArgumentException("itemType은 필수입니다.");
    }
    return userSubStatusOf(userSub, status) + USER_SUB_KEY_DELIMITER + itemType.getCode();
  }

  public String getId() { return id; }
  public String getUserSub() { return userSub; }
  public EmojiItemEntitlementType getItemType() { return itemType; }
  public String getItemId() { return itemId; }
  public String getEntitlementId() { return entitlementId; }
  public String getOrderId() { return orderId; }
  public String getPaymentId() { return paymentId; }
  public EmojiItemEntitlementStatus getStatus() { return status; }
  public String getName() { return name; }
  public String getDescription() { return description; }
  public String getPrimaryImageKey() { return primaryImageKey; }
  public String getEmojiItemCoverImageKey() { return emojiItemCoverImageKey; }
  public List<String> getEmojiItemImageKeyList() { return emojiItemImageKeyList; }
  public Boolean getIsDerivative() { return isDerivative; }
  public String getOwnerSub() { return ownerSub; }
  public String getOwnerNickname() { return ownerNickname; }
  public Instant getPurchasedAt() { return purchasedAt; }
  public Instant getRefundRequestedAt() { return refundRequestedAt; }
  public Instant getRefundedAt() { return refundedAt; }
  public String getPurchaseIdempotencyKey() { return purchaseIdempotencyKey; }
  public String getRefundIdempotencyKey() { return refundIdempotencyKey; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public Long getVer() { return ver; }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .userSub(userSub)
        .itemType(itemType)
        .itemId(itemId)
        .entitlementId(entitlementId)
        .orderId(orderId)
        .paymentId(paymentId)
        .status(status)
        .name(name)
        .description(description)
        .primaryImageKey(primaryImageKey)
        .emojiItemCoverImageKey(emojiItemCoverImageKey)
        .emojiItemImageKeyList(emojiItemImageKeyList)
        .isDerivative(isDerivative)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .purchasedAt(purchasedAt)
        .refundRequestedAt(refundRequestedAt)
        .refundedAt(refundedAt)
        .purchaseIdempotencyKey(purchaseIdempotencyKey)
        .refundIdempotencyKey(refundIdempotencyKey)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private EmojiItemEntitlementType itemType;
    private String itemId;
    private String entitlementId;
    private String orderId;
    private String paymentId;
    private EmojiItemEntitlementStatus status;
    private String name;
    private String description;
    private String primaryImageKey;
    private String emojiItemCoverImageKey;
    private List<String> emojiItemImageKeyList;
    private Boolean isDerivative;
    private String ownerSub;
    private String ownerNickname;
    private Instant purchasedAt;
    private Instant refundRequestedAt;
    private Instant refundedAt;
    private String purchaseIdempotencyKey;
    private String refundIdempotencyKey;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder itemType(EmojiItemEntitlementType v) { this.itemType = v; return this; }
    public Builder itemId(String v) { this.itemId = v; return this; }
    public Builder entitlementId(String v) { this.entitlementId = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder paymentId(String v) { this.paymentId = v; return this; }
    public Builder status(EmojiItemEntitlementStatus v) { this.status = v; return this; }
    public Builder name(String v) { this.name = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder primaryImageKey(String v) { this.primaryImageKey = v; return this; }
    public Builder emojiItemCoverImageKey(String v) { this.emojiItemCoverImageKey = v; return this; }
    public Builder emojiItemImageKeyList(List<String> v) { this.emojiItemImageKeyList = v; return this; }
    public Builder isDerivative(Boolean v) { this.isDerivative = v; return this; }
    public Builder ownerSub(String v) { this.ownerSub = v; return this; }
    public Builder ownerNickname(String v) { this.ownerNickname = v; return this; }
    public Builder purchasedAt(Instant v) { this.purchasedAt = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundedAt(Instant v) { this.refundedAt = v; return this; }
    public Builder purchaseIdempotencyKey(String v) {
      this.purchaseIdempotencyKey = v;
      return this;
    }
    public Builder refundIdempotencyKey(String v) {
      this.refundIdempotencyKey = v;
      return this;
    }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public EmojiItemEntitlement build() {
      return new EmojiItemEntitlement(
          id,
          userSub,
          itemType,
          itemId,
          entitlementId,
          orderId,
          paymentId,
          status,
          name,
          description,
          primaryImageKey,
          emojiItemCoverImageKey,
          emojiItemImageKeyList,
          isDerivative,
          ownerSub,
          ownerNickname,
          purchasedAt,
          refundRequestedAt,
          refundedAt,
          purchaseIdempotencyKey,
          refundIdempotencyKey,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
