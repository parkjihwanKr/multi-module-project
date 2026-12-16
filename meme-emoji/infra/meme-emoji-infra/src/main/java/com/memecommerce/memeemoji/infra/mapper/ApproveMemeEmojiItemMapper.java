package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiFinalStage;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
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

  public static MemeEmojiUpdateExpression toExpression(
      MemeEmojiApprovalActor actor, boolean isDraftStage, MemeEmojiPackStatus toStatus,
      boolean includesProductMetadata) {
    MemeEmojiUpdateExpression expression = toExpression(actor, isDraftStage, toStatus);
    if (!includesProductMetadata) {
      return expression;
    }
    return new MemeEmojiUpdateExpression(
        MemeEmojiDdbExpressions.updateApproveFinalByOwnerWithProductMetadata(),
        expression.conditionExpression());
  }

  public static MemeEmojiUpdateExpression toExpression(
      MemeEmojiApprovalActor actor,
      boolean isDraftStage,
      MemeEmojiPackStatus toStatus) {
    MemeEmojiUpdateExpression expression = toExpression(actor, isDraftStage);
    if (isDraftStage && MemeEmojiReviewStage.fromStatus(toStatus) != null) {
      return expression;
    }
    if (!isDraftStage && MemeEmojiFinalStage.fromStatus(toStatus) != null) {
      return expression;
    }
    return new MemeEmojiUpdateExpression(
        isDraftStage
            ? MemeEmojiDdbExpressions.removeReviewStageFromUpdate(expression.updateExpression())
            : MemeEmojiDdbExpressions.removeFinalStageFromUpdate(expression.updateExpression()),
        expression.conditionExpression());
  }

  public static Map<String, AttributeValue> toValues(
      String fromStatus,
      String toStatus,
      Instant updatedAt,
      boolean isDraftStage,
      MemeEmojiApprovalActor actor) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), stringAttr(fromStatus));
    values.put(MemeEmojiDdbExpressions.valueToStatus(), stringAttr(toStatus));
    MemeEmojiReviewStage reviewStage =
        MemeEmojiReviewStage.fromStatus(MemeEmojiPackStatus.fromCode(toStatus));
    if (reviewStage != null) {
      values.put(MemeEmojiDdbExpressions.valueReviewStage(), stringAttr(reviewStage.getCode()));
    }
    MemeEmojiFinalStage finalStage =
        MemeEmojiFinalStage.fromStatus(MemeEmojiPackStatus.fromCode(toStatus));
    if (finalStage != null) {
      values.put(MemeEmojiDdbExpressions.valueFinalStage(), stringAttr(finalStage.getCode()));
    }
    if (!isDraftStage) {
      if (MemeEmojiApprovalActor.OWNER.equals(actor)) {
        values.put(
            MemeEmojiDdbExpressions.valueFinalSubmit(),
            stringAttr(MemeEmojiPackStatus.FINAL_SUBMIT.getCode()));
      } else if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
        values.put(
            MemeEmojiDdbExpressions.valueFinalOwnerApproved(),
            stringAttr(MemeEmojiPackStatus.FINAL_OWNER_APPROVED.getCode()));
      }
    }
    values.put(MemeEmojiDdbExpressions.valueFalse(), boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueTrue(), boolAttr(true));
    values.put(MemeEmojiDdbExpressions.valueNull(), nullAttr());
    values.put(MemeEmojiDdbExpressions.valueNullType(), stringAttr("NULL"));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), instantAttr(updatedAt));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), numberAttr(1));
    return values;
  }
}
