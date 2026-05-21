package com.memecommerce.emoji.infra.mapper;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.NAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;

import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class GetEmojiItemMapper extends EmojiItemMapper {
  public static GetSummarizedEmojiResult toGetSummarizedEmojiResult(
      Map<String, AttributeValue> item) {
    return GetSummarizedEmojiResult.builder()
        .id(getString(item, ID))
        .name(getString(item, NAME))
        .description(getString(item, DESCRIPTION))
        .ownerSub(getString(item, OWNER_SUB))
        .status(getString(item, STATUS))
        .primaryImageKey(getString(item, PRIMARY_IMAGE_KEY))
        .createdAt(getString(item, CREATED_AT))
        .build();
  }
}
