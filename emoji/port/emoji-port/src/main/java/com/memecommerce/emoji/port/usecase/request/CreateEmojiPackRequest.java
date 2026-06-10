package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateEmojiPackRequest {

  private static final int MAX_TAG_COUNT = 3;

  private final String sub;
  private final String name;
  private final String description;
  private final boolean isDerivative;
  private final List<CreateEmojiImageRequest> emojiImageRequests;
  private final List<CatalogTag> tags;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean searchable;
  private final BigDecimal price;

  @Builder
  private CreateEmojiPackRequest(
      String sub,
      String name,
      String description,
      Boolean isDerivative,
      List<CreateEmojiImageRequest> emojiImageRequests,
      List<String> tags,
      Instant saleStartAt,
      Instant saleEndAt,
      Boolean searchable,
      String price
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.isDerivative = ValidationAssert.requireNonNull("isDerivative", isDerivative);
    this.emojiImageRequests = requireEmojiImageRequests(emojiImageRequests);
    this.tags = CatalogTag.listOf(normalizeTags(tags));
    this.saleStartAt = ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    this.searchable = ValidationAssert.requireNonNull("searchable", searchable);
    this.price = requirePositivePrice(price);

    ValidationAssert.requireTrue(
        this.saleEndAt.isAfter(this.saleStartAt),
        "saleEndAt은 saleStartAt보다 이후여야 합니다."
    );
  }

  public static CreateEmojiPackRequest of(
      String sub,
      String name,
      String description,
      Boolean isDerivative,
      List<CreateEmojiImageRequest> emojiImageRequests,
      List<String> tags,
      Instant saleStartAt,
      Instant saleEndAt,
      Boolean searchable,
      String price
  ) {
    return CreateEmojiPackRequest.builder()
        .sub(sub)
        .name(name)
        .description(description)
        .isDerivative(isDerivative)
        .emojiImageRequests(emojiImageRequests)
        .tags(tags)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .searchable(searchable)
        .price(price)
        .build();
  }

  private static List<CreateEmojiImageRequest> requireEmojiImageRequests(
      List<CreateEmojiImageRequest> emojiImageRequests
  ) {
    if (emojiImageRequests == null || emojiImageRequests.isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.REQUIRED_IMAGE_FILE
      );
    }

    ValidationAssert.requireTrue(
        emojiImageRequests.stream().noneMatch(image -> image == null),
        "emojiImageRequests에는 null이 포함될 수 없습니다."
    );

    return List.copyOf(emojiImageRequests);
  }

  private static List<String> normalizeTags(List<String> tags) {
    List<String> normalizedTags =
        ValidationAssert.normalizeList(tags);

    ValidationAssert.requireNoBlankElements(
        "tags",
        normalizedTags
    );

    ValidationAssert.requireTrue(
        normalizedTags.size() <= MAX_TAG_COUNT,
        "tags는 최대 3개까지 입력할 수 있습니다."
    );

    return List.copyOf(normalizedTags);
  }

  private static BigDecimal requirePositivePrice(String price) {
    String normalizedPrice =
        ValidationAssert.requireNonBlank(
            "price",
            price
        );

    final BigDecimal parsedPrice;

    try {
      parsedPrice = new BigDecimal(normalizedPrice);
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(
          "price는 유효한 숫자 형식이어야 합니다.", exception);
    }

    return ValidationAssert.requirePositive("price", parsedPrice);
  }
}
