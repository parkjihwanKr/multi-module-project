package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class RejectMemeEmojiItemMapper extends MemeEmojiItemMapper {

  private RejectMemeEmojiItemMapper() {}

  public static MemeEmojiUpdateExpression toExpression(boolean isDraftStage) {
    if (isDraftStage) {
      return new MemeEmojiUpdateExpression(
          MemeEmojiDdbExpressions.updateRejectDraft(),
          MemeEmojiDdbExpressions.conditionDraftReject());
    }
    return new MemeEmojiUpdateExpression(
        MemeEmojiDdbExpressions.updateRejectFinal(),
        MemeEmojiDdbExpressions.conditionFinalReject());
  }

  public static MemeEmojiUpdateExpression toExpression(
      boolean isDraftStage, MemeEmojiPackStatus toStatus) {
    MemeEmojiUpdateExpression expression = toExpression(isDraftStage);
    if (isDraftStage && MemeEmojiReviewStage.fromStatus(toStatus) != null) {
      return expression;
    }
    return new MemeEmojiUpdateExpression(
        isDraftStage
            ? MemeEmojiDdbExpressions.removeReviewStageFromUpdate(expression.updateExpression())
            : MemeEmojiDdbExpressions.removeFinalStageFromUpdate(expression.updateExpression()),
        expression.conditionExpression());
  }

  public static Map<String, AttributeValue> toValues(
      String fromStatus, MemeEmojiPackCommissionRejectReason reason, Instant updatedAt, boolean isDraftStage) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), stringAttr(fromStatus));
    values.put(
        MemeEmojiDdbExpressions.valueRejected(),
        stringAttr(isDraftStage
            ? MemeEmojiDdbExpressions.valueDraftRejectedStatus()
            : MemeEmojiDdbExpressions.valueFinalRejectedStatus()));
    values.put(MemeEmojiDdbExpressions.valueCommissionRejectReason(), stringAttr(reason.getCode()));
    values.put(MemeEmojiDdbExpressions.valueFalse(), boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueTrue(), boolAttr(true));
    values.put(MemeEmojiDdbExpressions.valueNullType(), stringAttr("NULL"));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), instantAttr(updatedAt));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), numberAttr(1));
    return values;
  }
}
