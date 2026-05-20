package com.memecommerce.emoji.infra.mapper;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.MIME_TYPE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ORIGINAL_FILENAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.SIZE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;

import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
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

    map.put(ID, AttributeValue.fromS(imageCommand.getId()));
    map.put(FILE_ID, AttributeValue.fromS(imageCommand.getFileId()));
    map.put(FILE_KEY, AttributeValue.fromS(imageCommand.getFileKey()));
    map.put(ORIGINAL_FILENAME, AttributeValue.fromS(nullToEmpty(imageCommand.getOriginalFilename())));
    map.put(MIME_TYPE, AttributeValue.fromS(nullToEmpty(imageCommand.getContentType())));
    map.put(STATUS, AttributeValue.fromS(EmojiImageStatus.PENDING.getCode()));
    map.put(
        PRIMARY,
        AttributeValue.builder()
            .bool(Boolean.TRUE.equals(imageCommand.getIsPrimary()))
            .build()
    );

    if (imageCommand.getSize() != null)
      map.put(SIZE, AttributeValue.fromN(String.valueOf(imageCommand.getSize())));

    return AttributeValue.builder()
        .m(map)
        .build();
  }
}
