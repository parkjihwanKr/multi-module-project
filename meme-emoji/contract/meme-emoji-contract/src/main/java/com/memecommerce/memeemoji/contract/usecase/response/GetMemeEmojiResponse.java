package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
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

  @Builder
  private GetMemeEmojiResponse(
      String id, String name, String description, String details,
      String memeName, String emojiName, String ownerNickname, String emojiIllustrator,
      BigDecimal amount, BigDecimal price, BigDecimal fee,
      Instant createdAt, Instant updatedAt, MemeEmojiPackStatus status){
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
        .build();
  }
}
