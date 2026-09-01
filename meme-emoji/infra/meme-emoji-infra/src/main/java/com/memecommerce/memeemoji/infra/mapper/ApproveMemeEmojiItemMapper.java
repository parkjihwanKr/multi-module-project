package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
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
            MemeEmojiDdbExpressions.updateApproveDraftByAdmin(),
            MemeEmojiDdbExpressions.conditionDraftApproveByAdmin());
      }
      if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
        return new MemeEmojiUpdateExpression(
            MemeEmojiDdbExpressions.updateApproveDraftByIllustrator(),
            MemeEmojiDdbExpressions.conditionDraftApproveByIllustrator());
      }
      throw new IllegalStateException("Unsupported draft approval actor.");
    }

    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbExpressions.updateApproveFinalByAdmin(),
          MemeEmojiDdbExpressions.conditionFinalApproveByAdmin());
    }
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbExpressions.updateApproveFinalByOwner(),
          MemeEmojiDdbExpressions.conditionFinalApproveByOwner());
    }
    throw new IllegalStateException("Unsupported final approval actor.");
  }

  public static Map<String, AttributeValue> toValues(
      String fromStatus, String toStatus, Instant updatedAt) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), stringAttr(fromStatus));
    values.put(MemeEmojiDdbExpressions.valueToStatus(), stringAttr(toStatus));
    values.put(MemeEmojiDdbExpressions.valueFalse(), boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueTrue(), boolAttr(true));
    values.put(MemeEmojiDdbExpressions.valueNull(), nullAttr());
    values.put(MemeEmojiDdbExpressions.valueNullType(), stringAttr("NULL"));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), instantAttr(updatedAt));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), numberAttr(1));
    return values;
  }
}
