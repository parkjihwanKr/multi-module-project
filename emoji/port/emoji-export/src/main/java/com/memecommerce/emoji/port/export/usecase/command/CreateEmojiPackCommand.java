package com.memecommerce.emoji.port.export.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class CreateEmojiPackCommand {

  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String ownerNickname;
  private final boolean derivative;
  private final List<EmojiImageCommand> images;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean searchable;
  private final long searchBoostScore;

  private CreateEmojiPackCommand(
      String id, String name, String description, String ownerSub, String ownerNickname,
      boolean derivative, List<EmojiImageCommand> images, List<CatalogTag> tags,
      BigDecimal price, Instant saleStartAt, Instant saleEndAt, boolean searchable,
      long searchBoostScore) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.derivative = derivative;
    if (images == null || images.isEmpty()) {
      throw new IllegalArgumentException("images must not be empty");
    }
    this.images = List.copyOf(images);
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = ValidationAssert.requirePositive("price", price);
    this.saleStartAt = ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
  }

  @Getter
  public static final class EmojiImageCommand {
    private final String fileId;
    private final String fileKey;
    private final String originalFilename;
    private final String contentType;
    private final long size;
    private final Boolean primary;

    public EmojiImageCommand(
        String fileId, String fileKey, String originalFilename, String contentType,
        long size, Boolean primary) {
      this.fileId = ValidationAssert.requireNonBlank("fileId", fileId);
      this.fileKey = ValidationAssert.requireNonBlank("fileKey", fileKey);
      this.originalFilename = ValidationAssert.requireNonBlank("originalFilename", originalFilename);
      this.contentType = ValidationAssert.requireNonBlank("contentType", contentType);
      this.size = ValidationAssert.requirePositive("size", size);
      this.primary = ValidationAssert.requireNonNull("primary", primary);
    }
  }
}
