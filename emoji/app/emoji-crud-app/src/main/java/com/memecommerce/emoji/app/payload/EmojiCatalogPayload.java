package com.memecommerce.emoji.app.payload;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** 이모지 Pack의 Commerce Catalog 표준 payload. */
public final class EmojiCatalogPayload {
  private static final String CATEGORY_DIGITAL = "DIGITAL";

  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final List<String> certificates;
  private final boolean certVisibility;
  private final String ownerSub;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final EmojiPackStatus status;
  private final Instant createdAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private EmojiCatalogPayload(String id, String name, String description, BigDecimal price,
      List<String> certificates, boolean certVisibility, String ownerSub, String ownerNickname,
      String coverImageKey, List<String> imageKeyList, List<CatalogTag> tags, boolean searchable,
      Long searchBoostScore, EmojiPackStatus status, Instant createdAt, Instant saleStartAt,
      Instant saleEndAt) {
    this.id = id; this.name = name; this.description = description; this.price = price;
    this.certificates = certificates == null ? List.of() : List.copyOf(certificates);
    this.certVisibility = certVisibility; this.ownerSub = ownerSub; this.ownerNickname = ownerNickname;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.searchable = searchable; this.searchBoostScore = searchBoostScore; this.status = status;
    this.createdAt = createdAt; this.saleStartAt = saleStartAt; this.saleEndAt = saleEndAt;
  }

  public static EmojiCatalogPayload of(String id, String name, String description, BigDecimal price,
      List<String> certificates, boolean certVisibility, String ownerSub, String ownerNickname,
      String coverImageKey, List<String> imageKeyList, List<CatalogTag> tags, boolean searchable,
      Long searchBoostScore, EmojiPackStatus status, Instant createdAt, Instant saleStartAt,
      Instant saleEndAt) {
    return new EmojiCatalogPayload(id, name, description, price, certificates, certVisibility,
        ownerSub, ownerNickname, coverImageKey, imageKeyList, tags, searchable, searchBoostScore,
        status, createdAt, saleStartAt, saleEndAt);
  }

  public String toJson(CommerceCatalogOutboxOutboundPortV1 outboxPort) {
    return outboxPort.serialize(SerializeProductCatalogCommand.withImageKeyList(
        SerializeProductCatalogCommand.ofCatalog(
            id, name, description, price.toPlainString(), CATEGORY_DIGITAL, null, null, ownerSub,
            ownerNickname, coverImageKey, tags.stream().map(CatalogTag::getCode).toList(), searchable,
            searchBoostScore, status.getCode(), UseCaseSupport.isoInstant(createdAt),
            UseCaseSupport.isoInstant(saleStartAt), UseCaseSupport.isoInstant(saleEndAt)), imageKeyList));
  }
}
