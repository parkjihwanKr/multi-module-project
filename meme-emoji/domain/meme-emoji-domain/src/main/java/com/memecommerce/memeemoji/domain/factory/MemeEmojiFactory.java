package com.memecommerce.memeemoji.domain.factory;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class MemeEmojiFactory {
  public MemeEmojiPack createInitialDraft(
      String memeEmojiPackId, String ownerSub, String memeId, String emojiPackId,
      String emojiIllustrator, String name, String description, Instant now) {
    return createInitialDraft(
        memeEmojiPackId, ownerSub, ownerSub, memeId, emojiPackId, emojiIllustrator, name,
        description, now);
  }

  public MemeEmojiPack createInitialDraft(
      String memeEmojiPackId, String ownerSub, String ownerNickname, String memeId,
      String emojiPackId, String emojiIllustrator, String name, String description, Instant now) {
    return MemeEmojiPack.builder()
        .id(memeEmojiPackId).ownerSub(ownerSub).ownerNickname(ownerNickname)
        .memeId(memeId).emojiId(emojiPackId)
        .emojiIllustrator(emojiIllustrator).name(name).description(description)
        .price(null).fee(null).status(MemeEmojiPackStatus.REVIEW_PENDING).previousStatus(null)
        .createdAt(now).updatedAt(now).isDeleted(false).deletedAt(null).ver(1L)
        .draftApprovedByAdmin(false).draftApprovedByIllustrator(false).draftRejected(false)
        .finalApprovedByAdmin(false).finalApprovedByOwner(false).finalRejected(false)
        .commissionRejectReason(null).refundReason(null).memeEmojiImageRefs(List.of()).tags(List.of())
        // 초안 단계에서는 판매 일정을 정하지 않는다. 필드 타입만 Instant로 유지한다.
        .searchable(false).searchBoostScore(0L).saleStartAt(null).saleEndAt(null)
        .requestLimit(1).build();
  }

  public MemeEmojiPack of(
      String ownerSub,
      String memeEmojiPackId,
      String memeId,
      String emojiId,
      String emojiIllustrator,
      String name,
      String description,
      String details,
      BigDecimal price,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      List<CatalogTag> tags,
      Boolean searchable,
      Long searchBoostScore,
      Instant saleStartAt,
      Instant saleEndAt,
      Instant now) {
    return MemeEmojiPack.builder()
        .id(memeEmojiPackId)
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .price(price)
        .fee(null)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .deletedAt(null)
        .previousStatus(null)
        .draftApprovedByAdmin(false)
        .draftApprovedByIllustrator(false)
        .draftRejected(false)
        .finalApprovedByAdmin(false)
        .finalApprovedByOwner(false)
        .finalRejected(false)
        .commissionRejectReason(null)
        .refundReason(null)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .requestLimit(1)
        .ver(1L)
        .status(MemeEmojiPackStatus.REVIEW_PENDING)
        .build();
  }
}
