package com.memecommerce.file.app.event.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.file.domain.exception.FileCustomException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** 파일 업로드 완료 후 이모지 초안 생성을 위해 사용하는 file-event-app 전용 workflow 입력이다. */
@lombok.Getter
public final class CreateEmojiDraftWorkflow {

  private final String userSub;
  private final String pubId;
  private final String nickname;
  private final String name;
  private final String description;
  private final boolean derivative;
  private final List<EmojiImage> images;
  private final List<String> tags;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean searchable;
  private final BigDecimal price;

  public CreateEmojiDraftWorkflow(
      String userSub,
      String pubId,
      String nickname,
      String name,
      String description,
      boolean derivative,
      List<EmojiImage> images,
      List<String> tags,
      Instant saleStartAt,
      Instant saleEndAt,
      boolean searchable,
      BigDecimal price) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.pubId = normalizeOptional(pubId);
    this.nickname = normalizeOptional(nickname);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    if (images == null || images.isEmpty())
      throw FileCustomException.invalidArgument("images must not be empty");
    this.images = List.copyOf(images);
    this.derivative = derivative;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.saleStartAt = ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    this.searchable = searchable;
    this.price = ValidationAssert.requirePositive("price", price);
  }

  private static String normalizeOptional(String value) {
    if (value == null || value.isBlank()) return null;
    return value.trim();
  }

  public boolean hasOwnerIdentity() {
    return pubId != null && nickname != null;
  }

  public record EmojiImage(
      long size, String mimeType, String fileKey, String originalFilename, Boolean primary) {
    public EmojiImage {
      if (size < 1) throw FileCustomException.invalidArgument("size must be positive");
      ValidationAssert.requireNonBlank("mimeType", mimeType);
      ValidationAssert.requireNonBlank("fileKey", fileKey);
      ValidationAssert.requireNonBlank("originalFilename", originalFilename);
      ValidationAssert.requireNonNull("primary", primary);
    }
  }
}
