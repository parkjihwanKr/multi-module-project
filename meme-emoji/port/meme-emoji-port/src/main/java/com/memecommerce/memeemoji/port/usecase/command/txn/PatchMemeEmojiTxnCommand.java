package com.memecommerce.memeemoji.port.usecase.command.txn;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiTxnCommand {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final String details;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Boolean searchable;
  private final long expectedVer;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;

  @Builder
  private PatchMemeEmojiTxnCommand(
      String id, String ownerSub, String name, String description,
      String details, List<CatalogTag> tags, BigDecimal price,
      Instant saleStartAt, Instant saleEndAt,
      Boolean searchable, long expectedVer, String catalogOutboxId, String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    ContentTextAssert.requireTitle("이름", name);
    this.name = name;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.details = details;
    this.tags = tags;
    this.price = price;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.searchable = searchable;
    this.expectedVer = ValidationAssert.requirePositive("expectedVer", expectedVer);
    this.catalogOutboxId = ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson =
        ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static PatchMemeEmojiTxnCommand of(
      String id, String ownerSub, String name, String description,
      String details, List<CatalogTag> tags, BigDecimal price,
      Instant saleStartAt, Instant saleEndAt,
      Boolean searchable, long expectedVer, String catalogOutboxId, String catalogPayloadToJson) {
    return PatchMemeEmojiTxnCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .details(details)
        .tags(tags)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .searchable(searchable)
        .expectedVer(expectedVer)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}
