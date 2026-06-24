package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.result.PatchMemeEmojiPackTxnResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final List<String> tags;
  private final String price;
  private final String saleStartAt;
  private final String saleEndAt;
  private final Boolean searchable;
  private final String status;
  private final String updatedAt;

  @Builder
  private PatchMemeEmojiResponse(
      String id,
      String name,
      String description,
      String details,
      List<CatalogTag> tags,
      BigDecimal price,
      Instant saleStartAt,
      Instant saleEndAt,
      Boolean searchable,
      MemeEmojiPackStatus status,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.tags = toTagCodes(tags);
    this.price = decimal(price);
    this.saleStartAt = UseCaseSupport.isoInstant(saleStartAt);
    this.saleEndAt = UseCaseSupport.isoInstant(saleEndAt);
    this.searchable = searchable;
    this.status = status.getCode();
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }

  public static PatchMemeEmojiResponse from(PatchMemeEmojiPackTxnResult patchResult) {
    return PatchMemeEmojiResponse.builder()
        .id(patchResult.getId())
        .name(patchResult.getName())
        .description(patchResult.getDescription())
        .details(patchResult.getDetails())
        .tags(patchResult.getTags())
        .price(patchResult.getPrice())
        .saleStartAt(patchResult.getSaleStartAt())
        .saleEndAt(patchResult.getSaleEndAt())
        .searchable(patchResult.getSearchable())
        .status(patchResult.getStatus())
        .updatedAt(patchResult.getUpdatedAt())
        .build();
  }

  private static List<String> toTagCodes(List<CatalogTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return List.of();
    }
    return tags.stream()
        .filter(Objects::nonNull)
        .map(CatalogTag::getCode)
        .toList();
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}
