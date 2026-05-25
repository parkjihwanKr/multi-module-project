package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeEmojiSummaryQueryMapper {
  private MemeEmojiSummaryQueryMapper() {}

  public static Map<String, String> expressionAttributeNames() {
    return MemeEmojiDdbConstants.SUMMARY_EXPRESSION_ATTRIBUTE_NAMES;
  }

  public static Map<String, AttributeValue> buildMineValues(
      GetSummarizedMemeEmojiQuery query) {
    if (query.getStatus() == null) {
      return Map.of(
          MemeEmojiDdbConstants.VALUE_OWNER_SUB,
          AttributeValue.builder().s(query.getOwnerSub()).build(),
          MemeEmojiDdbConstants.VALUE_IS_DELETED,
          AttributeValue.builder().bool(false).build()
      );
    }

    return Map.of(
        MemeEmojiDdbConstants.VALUE_OWNER_SUB,
        AttributeValue.builder().s(query.getOwnerSub()).build(),
        MemeEmojiDdbConstants.VALUE_STATUS,
        AttributeValue.builder().s(query.getStatus().getCode()).build(),
        MemeEmojiDdbConstants.VALUE_IS_DELETED,
        AttributeValue.builder().bool(false).build()
    );
  }

  public static String buildMineFilterExpression(GetSummarizedMemeEmojiQuery query) {
    if (query.getStatus() == null)
      return MemeEmojiDdbConstants.FILTER_IS_NOT_DELETED;
    return MemeEmojiDdbConstants.FILTER_MINE_WITH_STATUS;
  }

  public static Map<String, AttributeValue> buildPublicValues(MemeEmojiPackStatus status) {
    return Map.of(
        MemeEmojiDdbConstants.VALUE_STATUS,
        AttributeValue.builder().s(status.getCode()).build(),
        MemeEmojiDdbConstants.VALUE_IS_DELETED,
        AttributeValue.builder().bool(false).build()
    );
  }

  public static String buildPublicFilterExpression() {
    return MemeEmojiDdbConstants.FILTER_IS_NOT_DELETED;
  }
}
