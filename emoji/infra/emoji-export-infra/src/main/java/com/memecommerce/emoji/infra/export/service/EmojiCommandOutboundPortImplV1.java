package com.memecommerce.emoji.infra.export.service;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.infra.export.repository.EmojiCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackOwnerNicknameCommand;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiCommandOutboundPortImplV1 implements EmojiCommandOutboundPortV1 {
  private final EmojiCommandOutboundDdbAdapterV1 adapter;
  private final Clock clock;
  private final EmojiTxnServiceV1 emojiTxnService;

  @Override
  public EmojiPackSnapshot create(CreateEmojiPackCommand command) {
    Instant now = Instant.now(clock);
    EmojiPack emojiPack = emojiTxnService.create(
        com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand.of(
            command.getId(),
            command.getName(),
            command.getDescription(),
            command.getOwnerSub(),
            command.getOwnerNickname(),
            command.isDerivative(),
            command.getImages().stream().map(image -> CreateEmojiImageCommand.of(
                image.getFileId(), image.getFileKey(), image.getOriginalFilename(),
                image.getContentType(), image.getSize(), image.getPrimary())).toList(),
            command.getTags(),
            command.getPrice(),
            command.getSaleStartAt(),
            command.getSaleEndAt(),
            command.isSearchable(),
            command.getSearchBoostScore(),
            catalogPayload(command, now)));
    return toSnapshot(emojiPack);
  }

  private static String catalogPayload(CreateEmojiPackCommand command, Instant now) {
    String thumbnail = command.getImages().stream()
        .filter(image -> Boolean.TRUE.equals(image.getPrimary()))
        .findFirst()
        .orElse(command.getImages().get(0))
        .getFileKey();
    return "{" + field("id", command.getId()) + "," + field("name", command.getName()) + ","
        + field("description", command.getDescription()) + "," + field("price", command.getPrice().toPlainString()) + ","
        + field("category", "DIGITAL") + "," + field("color", null) + "," + field("size", null) + ","
        + "\"certificatesToString\":null,\"certVisibility\":false," + field("ownerSub", command.getOwnerSub()) + ","
        + field("ownerNickname", command.getOwnerNickname()) + "," + field("thumbnailImageKey", thumbnail) + ","
        + array("imageKeyList", command.getImages().stream().map(CreateEmojiPackCommand.EmojiImageCommand::getFileKey).toList()) + ","
        + array("tags", command.getTags().stream().map(tag -> tag.getCode()).toList()) + ","
        + "\"searchable\":" + command.isSearchable() + ",\"searchBoostScore\":" + command.getSearchBoostScore() + ","
        + field("status", EmojiPackStatus.REVIEW_PENDING.getCode()) + "," + field("createdAt", now.toString()) + ","
        + field("saleStartAt", command.getSaleStartAt().toString()) + "," + field("saleEndAt", command.getSaleEndAt().toString()) + "}";
  }

  private static String array(String name, java.util.List<String> values) {
    return "\"" + name + "\":[" + values.stream().map(EmojiCommandOutboundPortImplV1::value)
        .collect(Collectors.joining(",")) + "]";
  }

  private static String field(String name, String value) { return "\"" + name + "\":" + value(value); }
  private static String value(String value) {
    return value == null ? "null" : "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  @Override
  public EmojiPackSnapshot patchOnSaleStatus(PatchEmojiPackStatusCommand command){
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  @Override
  public EmojiPackSnapshot patchScheduledOnSaleStatus(PatchEmojiPackStatusCommand command) {
    return toSnapshot(adapter.patchScheduledOnSaleStatus(command, Instant.now(clock)));
  }

  @Override
  public EmojiPackSnapshot patchSaleEndedStatus(PatchEmojiPackStatusCommand command) {
    return toSnapshot(adapter.patchStatus(command, Instant.now(clock)));
  }

  @Override
  public void patchOwnerNickname(PatchEmojiPackOwnerNicknameCommand command) {
    adapter.patchOwnerNickname(command, Instant.now(clock));
  }

  private EmojiPackSnapshot toSnapshot(EmojiPack emojiPack){
    return EmojiPackSnapshot.from(emojiPack);
  }
}
