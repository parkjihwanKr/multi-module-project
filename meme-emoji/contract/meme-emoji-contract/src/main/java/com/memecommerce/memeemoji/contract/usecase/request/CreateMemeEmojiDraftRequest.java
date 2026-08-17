package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.contract.usecase.request.image.ImageOneRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftRequest {
  private final String sub;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final List<CatalogTag> tags;
  private final Boolean searchable;
  private final List<ImageOneRequest> imageRequests;

  @Builder
  private CreateMemeEmojiDraftRequest(
      String sub, String memeId, String emojiId, String name,
      String description, String details, String price,
      String saleStartAt, String saleEndAt,
      List<String> tags, Boolean searchable,
      List<ImageOneRequest> imageRequests) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.price = ValidationAssert.requirePositivePrice(price);

    this.saleStartAt = ValidationAssert.requireInstant("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireInstant("saleEndAt", saleEndAt);
    this.tags = CatalogTag.listOf(tags);
    this.searchable = ValidationAssert.requireNonNull("searchable", searchable);
    this.imageRequests = requireImageRequests(imageRequests);
  }

  public static CreateMemeEmojiDraftRequest of(
      String sub, String memeId, String emojiId, String name,
      String description, String details, String price,
      String saleStartAt, String saleEndAt,
      List<String> tags, Boolean searchable,
      List<ImageOneRequest> imageRequests) {
    return CreateMemeEmojiDraftRequest.builder()
        .sub(sub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .tags(tags)
        .searchable(searchable)
        .imageRequests(imageRequests)
        .build();
  }

  private static List<ImageOneRequest> requireImageRequests(List<ImageOneRequest> imageRequests) {
    ValidationAssert.requireNonNull("imageRequests", imageRequests);
    ValidationAssert.requireTrue(
        !imageRequests.isEmpty() && imageRequests.size() <= 10,
        "imageRequests must contain 1 to 10 items.");
    long primaryImageCount = imageRequests.stream()
        .filter(ImageOneRequest::isPrimary)
        .count();
    ValidationAssert.requireTrue(
        primaryImageCount == 1,
        "imageRequests must contain exactly one primary image.");
    return List.copyOf(imageRequests);
  }
}
