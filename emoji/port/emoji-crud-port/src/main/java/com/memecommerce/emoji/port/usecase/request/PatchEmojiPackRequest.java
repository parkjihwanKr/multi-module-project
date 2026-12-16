package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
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
public final class PatchEmojiPackRequest {

  private static final int MAX_TAG_COUNT = 3;

  private final String sub;
  private final String emojiPackId;
  private final String name;
  private final String description;
  private final Boolean isDerivative;
  private final List<PatchEmojiImageRequest> emojiImageRequests;
  private final List<CatalogTag> tags;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Boolean searchable;
  private final BigDecimal price;

  @Builder
  private PatchEmojiPackRequest(
      String sub,
      String emojiPackId,
      String name,
      String description,
      Boolean isDerivative,
      List<PatchEmojiImageRequest> emojiImageRequests,
      List<String> tags,
      String saleStartAt,
      String saleEndAt,
      Boolean searchable,
      String price
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.emojiPackId = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    ContentTextAssert.requireTitle("이름", name);
    this.name = normalizeBlankToNull(name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = normalizeBlankToNull(description);
    this.isDerivative = isDerivative;
    this.emojiImageRequests = normalizeEmojiImageRequests(emojiImageRequests);
    this.tags = tags == null ? null : CatalogTag.listOf(normalizeTags(tags));
    this.saleStartAt = ValidationAssert.requireInstant("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireInstant("saleEndAt", saleEndAt);
    this.searchable = searchable;
    this.price = normalizePrice(price);

    if (this.saleStartAt != null && this.saleEndAt != null) {
      ValidationAssert.requireTrue(
          this.saleEndAt.isAfter(this.saleStartAt),
          "saleEndAt은 saleStartAt보다 이후여야 합니다."
      );
    }

    if (!hasPatchValue()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "수정할 값이 하나 이상 필요합니다.");
    }
  }

  public static PatchEmojiPackRequest of(
      String sub,
      String emojiPackId,
      String name,
      String description,
      Boolean isDerivative,
      List<PatchEmojiImageRequest> emojiImageRequests,
      List<String> tags,
      String saleStartAt,
      String saleEndAt,
      Boolean searchable,
      String price
  ) {
    return PatchEmojiPackRequest.builder()
        .sub(sub)
        .emojiPackId(emojiPackId)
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

  public boolean hasPatchValue() {
    return name != null
        || description != null
        || hasDerivativeChange()
        || hasImageChanges()
        || hasTagChanges()
        || hasSaleStartAtChange()
        || hasSaleEndAtChange()
        || hasSearchableChange()
        || hasPriceChange();
  }

  public boolean hasDerivativeChange() {
    return isDerivative != null;
  }

  public boolean hasImageChanges() {
    return emojiImageRequests != null && !emojiImageRequests.isEmpty();
  }

  public boolean hasTagChanges() {
    return tags != null;
  }

  public boolean hasSaleStartAtChange() {
    return saleStartAt != null;
  }

  public boolean hasSaleEndAtChange() {
    return saleEndAt != null;
  }

  public boolean hasSearchableChange() {
    return searchable != null;
  }

  public boolean hasPriceChange() {
    return price != null;
  }

  public boolean isDerivative() {
    return Boolean.TRUE.equals(isDerivative);
  }

  public boolean isSearchable() {
    return Boolean.TRUE.equals(searchable);
  }

  private static List<PatchEmojiImageRequest> normalizeEmojiImageRequests(
      List<PatchEmojiImageRequest> emojiImageRequests
  ) {
    if (emojiImageRequests == null || emojiImageRequests.isEmpty()) {
      return List.of();
    }

    ValidationAssert.requireTrue(
        emojiImageRequests.stream().noneMatch(image -> image == null),
        "emojiImageRequests에는 null을 포함할 수 없습니다."
    );

    return List.copyOf(emojiImageRequests);
  }

  private static List<String> normalizeTags(List<String> tags) {
    List<String> normalizedTags = ValidationAssert.normalizeList(tags);

    ValidationAssert.requireNoBlankElements("tags", normalizedTags);
    ValidationAssert.requireTrue(
        normalizedTags.size() <= MAX_TAG_COUNT,
        "tags는 최대 3개까지 입력할 수 있습니다."
    );

    return List.copyOf(normalizedTags);
  }

  private static BigDecimal normalizePrice(String price) {
    String normalizedPrice = normalizeBlankToNull(price);
    if (normalizedPrice == null) return null;

    final BigDecimal parsedPrice;

    try {
      parsedPrice = new BigDecimal(normalizedPrice);
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(
          "price는 유효한 숫자 형식이어야 합니다.", exception);
    }

    return ValidationAssert.requirePositive("price", parsedPrice);
  }

  private static String normalizeBlankToNull(String value) {
    if (value == null) return null;

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }
}
