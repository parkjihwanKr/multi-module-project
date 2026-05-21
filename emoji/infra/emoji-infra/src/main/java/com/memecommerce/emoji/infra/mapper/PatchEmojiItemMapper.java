package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PatchEmojiItemMapper extends EmojiItemMapper {
  public static List<AttributeValue> toEmojiImageRefAttributeValues(
      List<PatchEmojiImageCommand> imageCommands) {
    if (imageCommands == null || imageCommands.isEmpty()) return List.of();

    return imageCommands.stream()
        .map(PatchEmojiItemMapper::toEmojiImageRefAttributeValue)
        .toList();
  }

  public static String resolvePrimaryImageKey(List<PatchEmojiImageCommand> imageCommands) {
    if (imageCommands == null || imageCommands.isEmpty()) return null;

    return imageCommands.stream()
        .filter(image -> Boolean.TRUE.equals(image.getIsPrimary()))
        .map(PatchEmojiImageCommand::getFileKey)
        .findFirst()
        .orElse(null);
  }

  private static AttributeValue toEmojiImageRefAttributeValue(PatchEmojiImageCommand imageCommand) {
    Map<String, AttributeValue> map = new HashMap<>();

    map.put(EmojiDdbConstants.ID, AttributeValue.fromS(imageCommand.getId()));
    map.put(EmojiDdbConstants.FILE_ID, AttributeValue.fromS(imageCommand.getFileId()));
    map.put(EmojiDdbConstants.FILE_KEY, AttributeValue.fromS(imageCommand.getFileKey()));
    map.put(EmojiDdbConstants.ORIGINAL_FILENAME, AttributeValue.fromS(nullToEmpty(imageCommand.getOriginalFilename())));
    map.put(EmojiDdbConstants.MIME_TYPE, AttributeValue.fromS(nullToEmpty(imageCommand.getContentType())));
    map.put(
        EmojiDdbConstants.STATUS,
        AttributeValue.fromS(
            (imageCommand.getStatus() == null ? EmojiImageStatus.PENDING : imageCommand.getStatus())
                .getCode()));
    map.put(
        EmojiDdbConstants.PRIMARY,
        AttributeValue.builder()
            .bool(Boolean.TRUE.equals(imageCommand.getIsPrimary()))
            .build()
    );

    if (imageCommand.getSize() != null)
      map.put(EmojiDdbConstants.SIZE, AttributeValue.fromN(String.valueOf(imageCommand.getSize())));
    if (imageCommand.getRejectReason() != null && !imageCommand.getRejectReason().isBlank()) {
      map.put(EmojiDdbConstants.REJECT_REASON, AttributeValue.fromS(imageCommand.getRejectReason()));
    }

    return AttributeValue.builder()
        .m(map)
        .build();
  }
}
