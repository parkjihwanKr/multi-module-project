package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CreateMemeEmojiItemMapper extends MemeEmojiItemMapper {
  private CreateMemeEmojiItemMapper() {}

  public static Map<String, AttributeValue> toItem(MemeEmoji memeEmoji) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();

    item.put(MemeEmojiDdbConstants.FIELD_ID, stringAttr(memeEmoji.getId()));
    item.put(MemeEmojiDdbConstants.FIELD_MEME_ID, stringAttr(memeEmoji.getMemeId()));
    item.put(MemeEmojiDdbConstants.FIELD_EMOJI_ID, stringAttr(memeEmoji.getEmojiId()));
    item.put(MemeEmojiDdbConstants.FIELD_OWNER_SUB, stringAttr(memeEmoji.getOwnerSub()));
    item.put(MemeEmojiDdbConstants.FIELD_NAME, stringAttr(memeEmoji.getName()));
    item.put(MemeEmojiDdbConstants.FIELD_DESCRIPTION, stringAttr(memeEmoji.getDescription()));
    item.put(MemeEmojiDdbConstants.FIELD_DETAILS, stringAttr(memeEmoji.getDetails()));
    item.put(MemeEmojiDdbConstants.FIELD_STATUS, stringAttr(memeEmoji.getStatus().getCode()));
    item.put(MemeEmojiDdbConstants.FIELD_IS_DELETED, boolAttr(memeEmoji.getIsDeleted()));
    item.put(MemeEmojiDdbConstants.FIELD_CREATED_AT, instantAttr(memeEmoji.getCreatedAt()));
    item.put(MemeEmojiDdbConstants.FIELD_UPDATED_AT, instantAttr(memeEmoji.getUpdatedAt()));
    item.put(MemeEmojiDdbConstants.FIELD_VER, numberAttr(memeEmoji.getVer()));

    if (memeEmoji.getDeletedAt() != null) {
      item.put(MemeEmojiDdbConstants.FIELD_DELETED_AT, instantAttr(memeEmoji.getDeletedAt()));
    } else {
      item.put(MemeEmojiDdbConstants.FIELD_DELETED_AT, nullAttr());
    }

    if (memeEmoji.getReason() != null) {
      item.put(MemeEmojiDdbConstants.FIELD_REASON, stringAttr(memeEmoji.getReason()));
    } else {
      item.put(MemeEmojiDdbConstants.FIELD_REASON, nullAttr());
    }

    return item;
  }
}
