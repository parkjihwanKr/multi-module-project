package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class ApproveMemeEmojiItemMapper extends MemeEmojiItemMapper {

  private ApproveMemeEmojiItemMapper() {}

  public static MemeEmojiUpdateExpression toExpression(
      MemeEmojiApprovalActor actor,
      boolean isDraftStage) {
    if (isDraftStage) {
      if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
        return new MemeEmojiUpdateExpression(
            MemeEmojiDdbConstants.UPDATE_APPROVE_DRAFT_BY_ADMIN,
            MemeEmojiDdbConstants.CONDITION_DRAFT_APPROVE_BY_ADMIN);
      }
      if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
        return new MemeEmojiUpdateExpression(
            MemeEmojiDdbConstants.UPDATE_APPROVE_DRAFT_BY_ILLUSTRATOR,
            MemeEmojiDdbConstants.CONDITION_DRAFT_APPROVE_BY_ILLUSTRATOR);
      }
      throw new IllegalStateException("Unsupported draft approval actor.");
    }

    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbConstants.UPDATE_APPROVE_FINAL_BY_ADMIN,
          MemeEmojiDdbConstants.CONDITION_FINAL_APPROVE_BY_ADMIN);
    }
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbConstants.UPDATE_APPROVE_FINAL_BY_OWNER,
          MemeEmojiDdbConstants.CONDITION_FINAL_APPROVE_BY_OWNER);
    }
    throw new IllegalStateException("Unsupported final approval actor.");
  }

  public static Map<String, AttributeValue> toValues(
      String fromStatus, String toStatus, Instant updatedAt) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_FROM_STATUS, stringAttr(fromStatus));
    values.put(MemeEmojiDdbConstants.VALUE_TO_STATUS, stringAttr(toStatus));
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_TRUE, boolAttr(true));
    values.put(MemeEmojiDdbConstants.VALUE_NULL, nullAttr());
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, instantAttr(updatedAt));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));
    return values;
  }
}
