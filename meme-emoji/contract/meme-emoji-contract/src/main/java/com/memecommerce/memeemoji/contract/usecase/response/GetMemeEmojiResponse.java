package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeEmojiResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final String memeName;
  private final String emojiName;
  private final String ownerNickname;
  private final String emojiIllustrator;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final String createdAt;
  private final String updatedAt;
  private final String status;
  private final List<ImageResponse> memeEmojiImageRefs;

  @Builder
  private GetMemeEmojiResponse(
      String id, String name, String description, String details,
      String memeName, String emojiName, String ownerNickname, String emojiIllustrator,
      BigDecimal amount, BigDecimal price, BigDecimal fee,
      Instant createdAt, Instant updatedAt, MemeEmojiPackStatus status,
      List<ImageResponse> memeEmojiImageRefs){
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.memeName = memeName;
    this.emojiName = emojiName;
    this.ownerNickname = ownerNickname;
    this.emojiIllustrator = emojiIllustrator;
    this.price = price;
    this.fee = fee;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
    this.status = status.getCode();
    this.memeEmojiImageRefs = memeEmojiImageRefs == null ? List.of() : List.copyOf(memeEmojiImageRefs);
  }

  public static GetMemeEmojiResponse from(
      MemeEmojiPack memeEmojiPack, String memeName, String emojiName, String ownerNickname) {
    return GetMemeEmojiResponse.builder()
        .id(memeEmojiPack.getId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .details(memeEmojiPack.getDetails())
        .memeName(memeName)
        .emojiName(emojiName)
        .ownerNickname(ownerNickname)
        .emojiIllustrator(memeEmojiPack.getEmojiIllustrator())
        .price(memeEmojiPack.getPrice())
        .fee(memeEmojiPack.getFee())
        .createdAt(memeEmojiPack.getCreatedAt())
        .updatedAt(memeEmojiPack.getUpdatedAt())
        .status(memeEmojiPack.getStatus())
        .memeEmojiImageRefs(toImageResponses(memeEmojiPack.getMemeEmojiImageRefs()))
        .build();
  }

  private static List<ImageResponse> toImageResponses(List<MemeEmojiImageRef> imageRefs) {
    if (imageRefs == null || imageRefs.isEmpty()) {
      return List.of();
    }
    return imageRefs.stream().map(ImageResponse::from).toList();
  }

  @Getter
  @Builder
  public static class ImageResponse {
    private final String id;
    private final String fileId;
    private final String bucket;
    private final String fileKey;
    private final String contentType;
    private final Long size;
    private final boolean primary;
    private final String status;
    private final String rejectReason;
    private final String createdAt;
    private final String updatedAt;

    private static ImageResponse from(MemeEmojiImageRef imageRef) {
      return ImageResponse.builder()
          .id(imageRef.getFileId())
          .fileId(imageRef.getFileId())
          .bucket(imageRef.getBucket())
          .fileKey(imageRef.getKey())
          .contentType(imageRef.getContentType())
          .size(imageRef.getSize())
          .primary(imageRef.isPrimary())
          .status(imageRef.getStatus().getCode())
          .rejectReason(imageRef.getRejectReason())
          .createdAt(UseCaseSupport.isoInstant(imageRef.getCreatedAt()))
          .updatedAt(UseCaseSupport.isoInstant(imageRef.getUpdatedAt()))
          .build();
    }
  }
}
