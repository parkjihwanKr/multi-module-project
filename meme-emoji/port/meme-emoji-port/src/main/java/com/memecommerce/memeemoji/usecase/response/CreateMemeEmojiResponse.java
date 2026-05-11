package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiResponse {

  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final String status;
  private final BigDecimal amount;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final String createdAt;
  private final String updatedAt;
  private final List<ImageFileResponse> imageFiles;

  @Builder
  private CreateMemeEmojiResponse(
      String id,
      String memeId,
      String emojiId,
      String name,
      String description,
      String details,
      String ownerSub,
      String emojiIllustrator,
      MemeEmojiStatus status,
      BigDecimal amount,
      BigDecimal price,
      BigDecimal fee,
      Instant createdAt,
      Instant updatedAt,
      List<ImageFileResponse> imageFiles) {
    this.id = id;
    this.memeId = memeId;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.details = details;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.status = status == null ? null : status.getCode();
    this.amount = amount;
    this.price = price;
    this.fee = fee;
    this.createdAt = toIsoInstantString(createdAt);
    this.updatedAt = toIsoInstantString(updatedAt);
    this.imageFiles = imageFiles == null ? List.of() : List.copyOf(imageFiles);
  }

  public static CreateMemeEmojiResponse from(
      MemeEmoji memeEmoji,
      List<ImageFileResponse> imageFiles) {
    return CreateMemeEmojiResponse.builder()
        .id(memeEmoji.getId())
        .memeId(memeEmoji.getMemeId())
        .emojiId(memeEmoji.getEmojiId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .details(memeEmoji.getDetails())
        .ownerSub(memeEmoji.getOwnerSub())
        .emojiIllustrator(memeEmoji.getEmojiIllustrator())
        .status(memeEmoji.getStatus())
        .amount(memeEmoji.getAmount())
        .price(memeEmoji.getPrice())
        .fee(memeEmoji.getFee())
        .createdAt(memeEmoji.getCreatedAt())
        .updatedAt(memeEmoji.getUpdatedAt())
        .imageFiles(imageFiles)
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  @Getter
  public static class ImageFileResponse {
    private final String id;
    private final String bucket;
    private final String key;
    private final String contentType;
    private final String createdAt;
    private final Long size;

    @Builder
    private ImageFileResponse(
        String id,
        String bucket,
        String key,
        String contentType,
        String createdAt,
        Long size) {
      this.id = id;
      this.bucket = bucket;
      this.key = key;
      this.contentType = contentType;
      this.createdAt = createdAt;
      this.size = size;
    }

    public static ImageFileResponse of(
        String id,
        String bucket,
        String key,
        String contentType,
        String createdAt,
        Long size) {
      return ImageFileResponse.builder()
          .id(id)
          .bucket(bucket)
          .key(key)
          .contentType(contentType)
          .createdAt(createdAt)
          .size(size)
          .build();
    }
  }
}
