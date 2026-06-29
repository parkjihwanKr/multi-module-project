package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SubmitMemeEmojiFinalsResponse {

  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final String status;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final String createdAt;
  private final String updatedAt;
  private final List<ImageFileResponse> imageFiles;
  private final Integer requestLimit;

  @Builder
  private SubmitMemeEmojiFinalsResponse(
      String id, String memeId, String emojiId, String name,
      String description, String details, String ownerSub, String emojiIllustrator,
      MemeEmojiPackStatus status, BigDecimal price, BigDecimal fee,
      Instant createdAt, Instant updatedAt, List<ImageFileResponse> imageFiles, Integer requestLimit) {
    this.id = id;
    this.memeId = memeId;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.details = details;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.status = status == null ? null : status.getCode();
    this.price = price;
    this.fee = fee;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
    this.imageFiles = imageFiles == null ? List.of() : List.copyOf(imageFiles);
    this.requestLimit = requestLimit;
  }

  public static SubmitMemeEmojiFinalsResponse from(
      MemeEmojiPack memeEmojiPack,
      List<ImageFileResponse> imageFiles) {
    return SubmitMemeEmojiFinalsResponse.builder()
        .id(memeEmojiPack.getId())
        .memeId(memeEmojiPack.getMemeId())
        .emojiId(memeEmojiPack.getEmojiId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .details(memeEmojiPack.getDetails())
        .ownerSub(memeEmojiPack.getOwnerSub())
        .emojiIllustrator(memeEmojiPack.getEmojiIllustrator())
        .status(memeEmojiPack.getStatus())
        .price(memeEmojiPack.getPrice())
        .fee(memeEmojiPack.getFee())
        .createdAt(memeEmojiPack.getCreatedAt())
        .updatedAt(memeEmojiPack.getUpdatedAt())
        .imageFiles(imageFiles)
        .requestLimit(memeEmojiPack.getRequestLimit())
        .build();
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
        String id, String bucket, String key,
        String contentType, String createdAt, Long size) {
      this.id = id;
      this.bucket = bucket;
      this.key = key;
      this.contentType = contentType;
      this.createdAt = createdAt;
      this.size = size;
    }

    public static ImageFileResponse of(
        String id, String bucket, String key,
        String contentType, Instant createdAt, Long size) {
      return ImageFileResponse.builder()
          .id(id)
          .bucket(bucket)
          .key(key)
          .contentType(contentType)
          .createdAt(UseCaseSupport.isoInstant(createdAt))
          .size(size)
          .build();
    }
  }
}
