package com.memecommerce.promotion.infra.register.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

/** 프로모션 등록 전 중복 대상과 기간을 조회한다. */
public class RegisterPromotionQueryDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final RegisterPromotionValidator validator;

  public RegisterPromotionQueryDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, RegisterPromotionValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public int countOverlappingRegistrationPeriod(Instant startAt, Instant endAt) {
    return getOverlappingRegistrationPeriods(startAt, endAt).size();
  }

  public boolean existsByTargetIdAndType(String targetId, PromotionType type) {
    validator.requireNonBlank(PromotionDdbSchema.FIELD_TARGET_ID, targetId);
    validator.requireNonNull(PromotionDdbSchema.FIELD_TYPE, type);

    Map<String, AttributeValue> cursor = null;
    do {
      var page =
          dynamoDbClient.query(
              QueryRequest.builder()
                  .tableName(table)
                  .indexName("ProductIdIndex")
                  .keyConditionExpression("productId = :id")
                  .filterExpression(
                      "#type = :type AND #status <> :ended AND #status <> :deleted AND #status <>"
                          + " :cancelled")
                  .expressionAttributeNames(Map.of("#type", "type", "#status", "status"))
                  .expressionAttributeValues(
                      Map.of(
                          ":id",
                          AttributeValue.fromS(targetId),
                          ":type",
                          AttributeValue.fromS(type.getCode()),
                          ":ended",
                          AttributeValue.fromS("ENDED"),
                          ":deleted",
                          AttributeValue.fromS("DELETED"),
                          ":cancelled",
                          AttributeValue.fromS("CANCELLED")))
                  .exclusiveStartKey(cursor)
                  .build());
      if (!page.items().isEmpty()) return true;
      cursor = page.lastEvaluatedKey();
    } while (cursor != null && !cursor.isEmpty());
    return false;
  }

  private List<Promotion> getOverlappingRegistrationPeriods(Instant startAt, Instant endAt) {
    validator.requireNonNull("startAt", startAt);
    validator.requireNonNull("endAt", endAt);

    Map<String, String> names =
        Map.of(
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_START_AT, PromotionDdbSchema.FIELD_START_AT,
            PromotionDdbExpressions.NAME_END_AT, PromotionDdbSchema.FIELD_END_AT,
            PromotionDdbExpressions.NAME_DELETED_AT, PromotionDdbSchema.FIELD_DELETED_AT);
    List<Promotion> promotions = new ArrayList<>();

    for (PromotionStatus status : registrationCandidateStatuses()) {
      Map<String, AttributeValue> values =
          Map.of(
              PromotionDdbExpressions.VALUE_STATUS, PromotionItemMapper.statusAttr(status),
              PromotionDdbExpressions.VALUE_DISPLAY_AT,
                  PromotionItemMapper.instantEpochMillisAttr(endAt),
              PromotionDdbExpressions.VALUE_START_AT,
                  PromotionItemMapper.instantEpochMillisAttr(startAt));
      Map<String, AttributeValue> lastEvaluatedKey = null;
      do {
        QueryResponse response =
            dynamoDbClient.query(
                QueryRequest.builder()
                    .tableName(table)
                    .indexName(PromotionDdbSchema.INDEX_STATUS_START_AT)
                    .keyConditionExpression(PromotionDdbExpressions.keyStatusAndStartAtLte())
                    .filterExpression(PromotionDdbExpressions.filterRegistrationOverlapAllTypes())
                    .expressionAttributeNames(names)
                    .expressionAttributeValues(values)
                    .exclusiveStartKey(lastEvaluatedKey)
                    .build());
        response.items().stream().map(PromotionItemMapper::toDomain).forEach(promotions::add);
        lastEvaluatedKey = response.lastEvaluatedKey();
      } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    }
    return promotions;
  }

  private static List<PromotionStatus> registrationCandidateStatuses() {
    return List.of(
        PromotionStatus.PAYMENT_PENDING,
        PromotionStatus.DRAFT_SUBMITTED,
        PromotionStatus.FINALS_PENDING,
        PromotionStatus.FINALS_REQUESTER_PENDING,
        PromotionStatus.COMING_SOON,
        PromotionStatus.ACTIVE);
  }
}
