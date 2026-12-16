package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbConstants;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class GetEmojiItemMapper extends EmojiItemMapper {
  public static GetSummarizedEmojiResult toGetSummarizedEmojiResult(
      Map<String, AttributeValue> item) {
    return GetSummarizedEmojiResult.builder()
        .id(getString(item, EmojiDdbSchema.FIELD_ID))
        .name(getString(item, EmojiDdbSchema.FIELD_NAME))
        .description(getString(item, EmojiDdbSchema.FIELD_DESCRIPTION))
        .ownerSub(getString(item, EmojiDdbSchema.FIELD_OWNER_SUB))
        .status(getString(item, EmojiDdbSchema.FIELD_STATUS))
        .primaryImageKey(getString(item, EmojiDdbSchema.FIELD_PRIMARY_IMAGE_KEY))
        .createdAt(getInstantString(item, EmojiDdbSchema.FIELD_CREATED_AT))
        .build();
  }
}
