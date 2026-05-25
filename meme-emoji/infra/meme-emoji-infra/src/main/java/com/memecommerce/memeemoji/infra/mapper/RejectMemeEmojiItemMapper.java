package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class RejectMemeEmojiItemMapper extends MemeEmojiItemMapper {

  private RejectMemeEmojiItemMapper() {}

  public static MemeEmojiUpdateExpression toExpression(boolean isDraftStage) {
    if (isDraftStage) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbConstants.UPDATE_REJECT_DRAFT,
          MemeEmojiDdbConstants.CONDITION_DRAFT_REJECT);
    }
    return new MemeEmojiUpdateExpression(
        MemeEmojiDdbConstants.UPDATE_REJECT_FINAL,
        MemeEmojiDdbConstants.CONDITION_FINAL_REJECT);
  }

  public static Map<String, AttributeValue> toValues(
      String fromStatus, MemeEmojiPackCancelReason reason, Instant updatedAt, boolean isDraftStage) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_FROM_STATUS, stringAttr(fromStatus));
    values.put(
        MemeEmojiDdbConstants.VALUE_REJECTED,
        stringAttr(isDraftStage
            ? MemeEmojiDdbConstants.STATUS_DRAFT_REJECTED
            : MemeEmojiDdbConstants.STATUS_FINAL_REJECTED));
    values.put(MemeEmojiDdbConstants.VALUE_REASON, stringAttr(reason.getCode()));
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_TRUE, boolAttr(true));
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, instantAttr(updatedAt));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));
    return values;
  }
}
