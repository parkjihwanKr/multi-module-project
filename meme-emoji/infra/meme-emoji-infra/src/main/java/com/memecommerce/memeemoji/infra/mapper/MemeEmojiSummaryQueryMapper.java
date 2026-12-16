package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiFinalStage;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiSummaryQueryMapper {
  private MemeEmojiSummaryQueryMapper() {}

  public static Map<String, String> expressionAttributeNames(
      GetSummarizedMemeEmojiQuery query) {
    return query.isMine()
        ? MemeEmojiDdbExpressions.namesForMineSummary()
        : MemeEmojiDdbExpressions.namesForPublicSummary();
  }

  public static Map<String, AttributeValue> buildMineValues(
      GetSummarizedMemeEmojiQuery query) {
    if (query.getFinalStage() != null) {
      return Map.of(
          MemeEmojiDdbExpressions.valueOwnerSub(),
          AttributeValue.builder().s(query.getOwnerSub()).build(),
          MemeEmojiDdbExpressions.valueFinalStage(),
          AttributeValue.builder().s(query.getFinalStage().getCode()).build(),
          MemeEmojiDdbExpressions.valueIsDeleted(),
          AttributeValue.builder().bool(false).build()
      );
    }
    if (query.getStatus() == null) {
      return Map.of(
          MemeEmojiDdbExpressions.valueOwnerSub(),
          AttributeValue.builder().s(query.getOwnerSub()).build(),
          MemeEmojiDdbExpressions.valueIsDeleted(),
          AttributeValue.builder().bool(false).build()
      );
    }

    return Map.of(
        MemeEmojiDdbExpressions.valueOwnerSub(),
        AttributeValue.builder().s(query.getOwnerSub()).build(),
        MemeEmojiDdbExpressions.valueStatus(),
        AttributeValue.builder().s(query.getStatus().getCode()).build(),
        MemeEmojiDdbExpressions.valueIsDeleted(),
        AttributeValue.builder().bool(false).build()
    );
  }

  public static String buildMineFilterExpression(GetSummarizedMemeEmojiQuery query) {
    if (query.getFinalStage() != null) {
      return MemeEmojiDdbExpressions.filterIsNotDeleted()
          + " AND " + MemeEmojiDdbExpressions.nameFinalStage()
          + " = " + MemeEmojiDdbExpressions.valueFinalStage();
    }
    if (query.getStatus() == null)
      return MemeEmojiDdbExpressions.filterIsNotDeleted();
    return MemeEmojiDdbExpressions.filterMineWithStatus();
  }

  public static Map<String, AttributeValue> buildPublicValues(MemeEmojiPackStatus status) {
    return Map.of(
        MemeEmojiDdbExpressions.valueStatus(),
        AttributeValue.builder().s(status.getCode()).build(),
        MemeEmojiDdbExpressions.valueIsDeleted(),
        AttributeValue.builder().bool(false).build()
    );
  }

  public static Map<String, AttributeValue> buildReviewStageValues(MemeEmojiReviewStage reviewStage) {
    return Map.of(
        MemeEmojiDdbExpressions.valueReviewStage(),
        AttributeValue.builder().s(reviewStage.getCode()).build(),
        MemeEmojiDdbExpressions.valueIsDeleted(),
        AttributeValue.builder().bool(false).build()
    );
  }

  public static Map<String, AttributeValue> buildFinalStageValues(MemeEmojiFinalStage finalStage) {
    return Map.of(
        MemeEmojiDdbExpressions.valueFinalStage(),
        AttributeValue.builder().s(finalStage.getCode()).build(),
        MemeEmojiDdbExpressions.valueIsDeleted(),
        AttributeValue.builder().bool(false).build()
    );
  }

  public static String buildPublicFilterExpression() {
    return MemeEmojiDdbExpressions.filterIsNotDeleted();
  }
}
