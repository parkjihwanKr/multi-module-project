package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class GetEmojiItemMapper extends EmojiItemMapper {
  public static GetSummarizedEmojiResult toGetSummarizedEmojiResult(
      Map<String, AttributeValue> item) {
    return GetSummarizedEmojiResult.builder()
        .id(getString(item, EmojiDdbConstants.ID))
        .name(getString(item, EmojiDdbConstants.NAME))
        .description(getString(item, EmojiDdbConstants.DESCRIPTION))
        .ownerSub(getString(item, EmojiDdbConstants.OWNER_SUB))
        .status(getString(item, EmojiDdbConstants.STATUS))
        .primaryImageKey(getString(item, EmojiDdbConstants.PRIMARY_IMAGE_KEY))
        .createdAt(getInstantString(item, EmojiDdbConstants.CREATED_AT))
        .build();
  }
}
