package com.memecommerce.promotion.infra.export.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionImageRefStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionSummaryMapper;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.port.export.usecase.command.PatchPromotionOwnerNicknameCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class PromotionOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public PromotionOutboundDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
  }

  public Optional<PromotionSummary> getSummaryBySub(String sub) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(
                        Map.of(PromotionDdbSchema.FIELD_ID, stringAttr(PromotionSummary.idOf(sub))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.ofNullable(PromotionSummaryMapper.toDomain(item));
  }

  public Optional<Promotion> getById(String promotionId) {
    if (promotionId == null || promotionId.isBlank()) {
      throw new IllegalArgumentException("promotionId is required");
    }

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(PromotionDdbSchema.FIELD_ID, stringAttr(promotionId)))
                    .consistentRead(true)
                    .build())
            .item();
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(PromotionItemMapper.toDomain(item));
  }

  public void patchOwnerNickname(PatchPromotionOwnerNicknameCommand command, Instant now) {
    if (command == null || now == null) {
      throw new IllegalArgumentException("command and now are required");
    }

    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(PromotionDdbSchema.INDEX_USER_SUB_CREATED_AT)
              .keyConditionExpression("#userSub = :userSub")
              .filterExpression("attribute_exists(#targetId)")
              .expressionAttributeNames(
                  Map.of(
                      "#userSub", PromotionDdbSchema.FIELD_USER_SUB,
                      "#targetId", PromotionDdbSchema.FIELD_TARGET_ID))
              .expressionAttributeValues(
                  Map.of(":userSub", AttributeValue.fromS(command.getUserSub())));
      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        request.exclusiveStartKey(lastEvaluatedKey);
      }
      QueryResponse page = dynamoDbClient.query(request.build());
      for (Map<String, AttributeValue> item : page.items()) {
        AttributeValue id = item.get(PromotionDdbSchema.FIELD_ID);
        if (id != null && id.s() != null && !id.s().isBlank()) {
          updateOwnerNickname(id.s(), command.getOwnerNickname(), now);
        }
      }
      lastEvaluatedKey = page.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
  }

  public void submitFinalImage(SubmitPromotionFinalImageCommand command, Instant now) {
    if (command == null || now == null) {
      throw new IllegalArgumentException("command and now are required");
    }
    PromotionImageRef image =
        PromotionImageRef.of(
            command.image().fileId(),
            command.image().bucket(),
            command.image().key(),
            command.image().contentType(),
            command.image().size(),
            true,
            PromotionImageRefStatus.PENDING,
            null,
            command.image().createdAt(),
            now);
    Map<String, AttributeValue> imageValue =
        PromotionItemMapper.toItem(Promotion.builder().imageRef(image).build())
            .get(PromotionDdbSchema.FIELD_IMAGE_REF)
            .m();
    Map<String, String> names = new java.util.HashMap<>(PromotionDdbExpressions.namesForSubmitFinalImage());
    Map<String, AttributeValue> values = new java.util.HashMap<>(Map.of(
        PromotionDdbExpressions.VALUE_IMAGE_REF, AttributeValue.fromM(imageValue),
        PromotionDdbExpressions.VALUE_FINALS_PENDING, AttributeValue.fromS(command.expectedStatus()),
        PromotionDdbExpressions.VALUE_FINALS_REQUESTER_PENDING, AttributeValue.fromS(command.nextStatus()),
        PromotionDdbExpressions.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli()))));
    String expression = PromotionDdbExpressions.updateSubmitFinalImage();
    if (command.mobileImage() != null) {
      var mobile = command.mobileImage();
      var ref = PromotionImageRef.of(mobile.fileId(), mobile.bucket(), mobile.key(),
          mobile.contentType(), mobile.size(), false, PromotionImageRefStatus.PENDING,
          null, mobile.createdAt(), now);
      names.put("#mobileImageRef", PromotionDdbSchema.FIELD_MOBILE_IMAGE_REF);
      values.put(":mobileImageRef", PromotionItemMapper.toItem(
          Promotion.builder().mobileImageRef(ref).build()).get(PromotionDdbSchema.FIELD_MOBILE_IMAGE_REF));
      expression += ", #mobileImageRef = :mobileImageRef";
    }
    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(PromotionDdbSchema.FIELD_ID, stringAttr(command.promotionId())))
            .conditionExpression(
                PromotionDdbExpressions.conditionExistsIdAndMatchFinalsPendingStatus())
            .updateExpression(expression)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .build());
  }

  private void updateOwnerNickname(String id, String ownerNickname, Instant now) {
    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(PromotionDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
            .conditionExpression("attribute_exists(#id)")
            .updateExpression("SET #ownerNickname = :ownerNickname, #updatedAt = :updatedAt")
            .expressionAttributeNames(
                Map.of(
                    "#id", PromotionDdbSchema.FIELD_ID,
                    "#ownerNickname", PromotionDdbSchema.FIELD_OWNER_NICKNAME,
                    "#updatedAt", PromotionDdbSchema.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    ":ownerNickname", AttributeValue.fromS(ownerNickname),
                    ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
            .build());
  }

  private static AttributeValue stringAttr(String value) {
    // 1) 문자열 값을 DynamoDB AttributeValue로 변환한다.
    return AttributeValue.builder().s(value).build();
  }
}
