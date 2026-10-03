package com.memecommerce.memeemoji.app.payload;

import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.util.List;

/** 관리자 최종 승인 시 Commerce Catalog Outbox에 저장할 밈모지 판매 등록 payload. */
public final class MemeEmojiCatalogPayload {
  private static final String MEME_EMOJI_CATEGORY = "DIGITAL";
  private final MemeEmojiPack memeEmojiPack;
  private final List<MemeEmojiImageRef> imageRefs;
  private final String ownerNickname;
  private final MemeEmojiPackStatus status;

  private MemeEmojiCatalogPayload(
      MemeEmojiPack memeEmojiPack,
      List<MemeEmojiImageRef> imageRefs,
      String ownerNickname,
      MemeEmojiPackStatus status) {
    this.memeEmojiPack = memeEmojiPack;
    this.imageRefs = List.copyOf(imageRefs);
    this.ownerNickname = ownerNickname;
    this.status = status;
  }

  public static MemeEmojiCatalogPayload of(
      MemeEmojiPack memeEmojiPack,
      List<MemeEmojiImageRef> imageRefs,
      String ownerNickname,
      MemeEmojiPackStatus status) {
    return new MemeEmojiCatalogPayload(memeEmojiPack, imageRefs, ownerNickname, status);
  }

  public String toJson(CommerceCatalogOutboxOutboundPortV1 outboxPort) {
    requireSaleMetadata();

    SerializeProductCatalogCommand command = SerializeProductCatalogCommand.withImageKeyList(
        SerializeProductCatalogCommand.ofCatalog(
        memeEmojiPack.getId(),
        memeEmojiPack.getName(),
        memeEmojiPack.getDescription(),
        memeEmojiPack.getPrice().toPlainString(),
        MEME_EMOJI_CATEGORY,
        null,
        null,
        memeEmojiPack.getOwnerSub(),
        ownerNickname,
        resolveCoverImageKey(),
        memeEmojiPack.getTags().stream().map(CatalogTag::getCode).toList(),
        Boolean.TRUE.equals(memeEmojiPack.isSearchable()),
        memeEmojiPack.getSearchBoostScore(),
        status.getCode(),
        UseCaseSupport.isoInstant(memeEmojiPack.getCreatedAt()),
        UseCaseSupport.isoInstant(memeEmojiPack.getSaleStartAt()),
        UseCaseSupport.isoInstant(memeEmojiPack.getSaleEndAt())),
        imageRefs.stream().map(MemeEmojiImageRef::getKey).toList());
    return outboxPort.serialize(command);
  }

  private void requireSaleMetadata() {
    if (memeEmojiPack.getPrice() == null
        || memeEmojiPack.getSaleStartAt() == null
        || memeEmojiPack.getSaleEndAt() == null) {
      throw new IllegalStateException("밈모지 판매 가격과 판매 기간이 확정되어야 최종 승인할 수 있습니다.");
    }

    if (!memeEmojiPack.getSaleEndAt().isAfter(memeEmojiPack.getSaleStartAt())) {
      throw new IllegalStateException("밈모지 판매 종료일은 판매 시작일 이후여야 합니다.");
    }
  }

  private String resolveCoverImageKey() {
    return imageRefs.stream()
        .filter(MemeEmojiImageRef::isPrimary)
        .filter(ref -> MemeEmojiImageRefStatus.APPROVED.equals(ref.getStatus()))
        .map(MemeEmojiImageRef::getKey)
        .findFirst()
        .orElse(null);
  }
}
