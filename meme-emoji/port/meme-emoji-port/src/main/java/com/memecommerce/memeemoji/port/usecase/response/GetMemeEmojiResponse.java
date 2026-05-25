package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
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
  private final String ownerSub;
  private final String emojiIllustrator;
  private final BigDecimal amount;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final String createdAt;
  private final String updatedAt;
  private final String status;

  @Builder
  private GetMemeEmojiResponse(
      String id, String name, String description, String details,
      String memeName, String emojiName, String ownerSub, String emojiIllustrator,
      BigDecimal amount, BigDecimal price, BigDecimal fee,
      Instant createdAt, Instant updatedAt, MemeEmojiPackStatus status){
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.memeName = memeName;
    this.emojiName = emojiName;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.amount = amount;
    this.price = price;
    this.fee = fee;
    this.createdAt = toIsoInstantString(createdAt);
    this.updatedAt = toIsoInstantString(updatedAt);
    this.status = status.getCode();
  }

  public static GetMemeEmojiResponse from(MemeEmojiPack memeEmojiPack, String memeName, String emojiName){
    return GetMemeEmojiResponse.builder()
        .id(memeEmojiPack.getId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .details(memeEmojiPack.getDetails())
        .memeName(memeName)
        .emojiName(emojiName)
        .ownerSub(memeEmojiPack.getOwnerSub())
        .emojiIllustrator(memeEmojiPack.getEmojiIllustrator())
        .amount(memeEmojiPack.getAmount())
        .price(memeEmojiPack.getPrice())
        .fee(memeEmojiPack.getFee())
        .createdAt(memeEmojiPack.getCreatedAt())
        .updatedAt(memeEmojiPack.getUpdatedAt())
        .status(memeEmojiPack.getStatus())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
