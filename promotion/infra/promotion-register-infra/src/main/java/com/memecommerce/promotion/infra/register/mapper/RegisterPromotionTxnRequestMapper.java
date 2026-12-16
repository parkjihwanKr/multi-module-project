package com.memecommerce.promotion.infra.register.mapper;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class RegisterPromotionTxnRequestMapper {
  private RegisterPromotionTxnRequestMapper() {}

  public static Put buildCreatePromotionPut(String table, Promotion promotion) {
    return Put.builder()
        .tableName(table)
        .item(PromotionItemMapper.toItem(promotion))
        .conditionExpression(PromotionDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(Map.of(
            PromotionDdbExpressions.NAME_ID,
            PromotionDdbSchema.FIELD_ID))
        .build();
  }
  public static Update buildCreatePromotionSummaryUpdate(
      String table,
      String userSub,
      PromotionStatus status,
      Instant now) {
    String statusCountName = statusCountAttributeName(status);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PromotionDdbExpressions.VALUE_USER_SUB, AttributeValue.fromS(userSub));
    values.put(PromotionDdbExpressions.VALUE_CREATED_AT, epochMillis(now));
    values.put(PromotionDdbExpressions.VALUE_UPDATED_AT, epochMillis(now));
    values.put(PromotionDdbExpressions.VALUE_ZERO, AttributeValue.fromN("0"));
    values.put(PromotionDdbExpressions.VALUE_ONE, AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(table)
        .key(Map.of(
            PromotionDdbSchema.FIELD_ID,
            AttributeValue.fromS(PromotionSummary.idOf(userSub))))
        .updateExpression(PromotionDdbExpressions.updateCreatePromotionSummary(
            statusCountName != null))
        .expressionAttributeNames(PromotionDdbExpressions.namesForPromotionSummaryFields(
            statusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  private static String statusCountAttributeName(PromotionStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PAYMENT_PENDING, PAYMENT_COMPLETE -> PromotionDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case DRAFT_SUBMITTED -> PromotionDdbSchema.FIELD_DRAFT_SUBMITTED_COUNT;
      case FINALS_PENDING, FINALS_REQUESTER_PENDING, REQUESTER_APPROVED, FINALS_REQUESTER_REJECTED,
          FINALS_ADMIN_REJECTED, IMAGE_SUBMITTED -> null;
      case COMING_SOON -> PromotionDdbSchema.FIELD_COMING_SOON_COUNT;
      case ACTIVE -> PromotionDdbSchema.FIELD_ACTIVE_COUNT;
      case CANCELLED -> null;
      case ENDED -> PromotionDdbSchema.FIELD_ENDED_COUNT;
      case DRAFT_REJECTED -> PromotionDdbSchema.FIELD_DRAFT_REJECTED_COUNT;
      case DELETED -> PromotionDdbSchema.FIELD_DELETED_COUNT;
    };
  }

  private static AttributeValue epochMillis(Instant now) {
    return AttributeValue.fromN(Long.toString(now.toEpochMilli()));
  }
}
