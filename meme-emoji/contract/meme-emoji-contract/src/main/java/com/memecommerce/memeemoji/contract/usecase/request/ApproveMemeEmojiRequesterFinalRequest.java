package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Getter;

@Getter
public final class ApproveMemeEmojiRequesterFinalRequest {
  private final String sub;
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final List<CatalogTag> tags;
  private final List<FinalMemeEmojiImageDecisionRequest> imageDecisions;

  private ApproveMemeEmojiRequesterFinalRequest(
      String sub, String id, String name, String description, Instant saleStartAt, Instant saleEndAt,
      BigDecimal price,
      List<String> tags, List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.price = ValidationAssert.requireNonNull("price", price);
    if (price.signum() < 0) {
      throw new IllegalArgumentException("price는 0 이상이어야 합니다.");
    }
    this.saleStartAt = ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    if (!saleEndAt.isAfter(saleStartAt)) {
      throw new IllegalArgumentException("saleEndAt은 saleStartAt 이후여야 합니다.");
    }
    this.tags = CatalogTag.listOf(tags);
    this.imageDecisions = ValidationAssert.requireNonNull("imageDecisions", imageDecisions);
  }

  public static ApproveMemeEmojiRequesterFinalRequest of(
      String sub, String id, String name, String description, Instant saleStartAt, Instant saleEndAt,
      BigDecimal price,
      List<String> tags, List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    return new ApproveMemeEmojiRequesterFinalRequest(
        sub, id, name, description, saleStartAt, saleEndAt, price, tags, imageDecisions);
  }
}
