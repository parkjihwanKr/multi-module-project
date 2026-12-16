package com.memecommerce.emoji.item.entitlement.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemEntitlementSummaryPageResponse {
  private final String id;
  private final String userSub;
  private final String itemType;
  private final String itemId;
  private final String entitlementId;
  private final String orderId;
  private final String paymentId;
  private final String status;
  private final String name;
  private final String description;
  private final String primaryImageKey;
  private final String emojiItemCoverImageKey;
  private final List<String> emojiItemImageKeyList;
  private final List<ReactionImage> reactionImages;

  public record ReactionImage(String id, String imageKey) {}
  private final String ownerSub;
  private final String ownerNickname;
  private final String purchasedAt;
  private final String refundRequestedAt;
  private final String refundedAt;

  @Builder
  private GetEmojiItemEntitlementSummaryPageResponse(
      String id,
      String userSub,
      String itemType,
      String itemId,
      String entitlementId,
      String orderId,
      String paymentId,
      String status,
      String name,
      String description,
      String primaryImageKey,
      String emojiItemCoverImageKey,
      List<String> emojiItemImageKeyList,
      List<ReactionImage> reactionImages,
      String ownerSub,
      String ownerNickname,
      String purchasedAt,
      String refundRequestedAt,
      String refundedAt) {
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
    this.reactionImages = List.copyOf(reactionImages);
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
    this.purchasedAt = purchasedAt;
    this.refundRequestedAt = refundRequestedAt;
    this.refundedAt = refundedAt;
  }

  public static GetEmojiItemEntitlementSummaryPageResponse of(
      String id,
      String userSub,
      String itemType,
      String itemId,
      String entitlementId,
      String orderId,
      String paymentId,
      String status,
      String name,
      String description,
      String primaryImageKey,
      String emojiItemCoverImageKey,
      List<String> emojiItemImageKeyList,
      List<ReactionImage> reactionImages,
      String ownerSub,
      String ownerNickname,
      Instant purchasedAt,
      Instant refundRequestedAt,
      Instant refundedAt) {
    return GetEmojiItemEntitlementSummaryPageResponse.builder()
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
        .reactionImages(reactionImages)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .purchasedAt(UseCaseSupport.isoInstant(purchasedAt))
        .refundRequestedAt(UseCaseSupport.isoInstant(refundRequestedAt))
        .refundedAt(UseCaseSupport.isoInstant(refundedAt))
        .build();
  }
}
