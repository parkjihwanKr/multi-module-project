package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.infra.ddb.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.ddb.constants.ProductDdbTokens;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class ProductTxnRequestMapper {

  private ProductTxnRequestMapper() {}

  public static Update buildTouchProductSummaryUpdate(
      String productTable,
      String userSub,
      Instant now
  ) {
    return Update.builder()
        .tableName(productTable)
        .key(Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.fromS(ProductSummary.idOf(userSub))))
        .updateExpression(ProductDdbExpressions.updateTouchProductSummary())
        .expressionAttributeNames(ProductDdbExpressions.namesForProductSummaryTouch())
        .expressionAttributeValues(Map.of(
            ProductDdbTokens.VALUE_UPDATED_AT,
            AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build();
  }

  public static Update buildProductSummaryStatusTransitionUpdate(
      String productTable,
      String userSub,
      ProductStatus fromStatus,
      ProductStatus toStatus,
      Instant now
  ) {
    if (fromStatus == toStatus) {
      return buildTouchProductSummaryUpdate(productTable, userSub, now);
    }

    String fromStatusCountName = statusCountAttributeName(fromStatus);
    String toStatusCountName = statusCountAttributeName(toStatus);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        ProductDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(ProductDdbTokens.VALUE_ZERO, AttributeValue.fromN("0"));
    values.put(ProductDdbTokens.VALUE_ONE, AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.fromS(ProductSummary.idOf(userSub))))
        .updateExpression(ProductDdbExpressions.updateProductSummaryStatusTransition(
            fromStatusCountName != null,
            toStatusCountName != null))
        .expressionAttributeNames(
            ProductDdbExpressions.namesForProductSummaryStatusTransition(
                fromStatusCountName,
                toStatusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildUpdateProductStatus(
      String productTable, ApproveRejectProductTxnCommand command,
      ProductStatus status, Instant now) {
    Map<String, AttributeValue> values = Map.of(
        ProductDdbExpressions.valueStatus(),
        AttributeValue.fromS(status.getCode()),
        ProductDdbExpressions.valueExpectedStatus(),
        AttributeValue.fromS(ProductStatus.REVIEW_PENDING.getCode()),
        ProductDdbExpressions.valueExpectedVer(),
        AttributeValue.fromN(Long.toString(command.getExpectedVer())),
        ProductDdbExpressions.valueUpdatedAt(),
        AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        ProductDdbExpressions.valueStatusCreatedAt(),
        AttributeValue.fromS(status.getCode() + "#" + now.toEpochMilli()),
        ProductDdbExpressions.valueOne(),
        AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updateProductStatus())
        .conditionExpression(ProductDdbExpressions.conditionReviewPendingAndExpectedVer())
        .expressionAttributeNames(ProductDdbExpressions.namesForProductStatusUpdate())
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildSoftDeleteRestoreProductUpdate(
      String productTable, SoftDeleteRestoreProductTxnCommand command, Instant now) {
    // 1) Product PK 생성
    Map<String, AttributeValue> key =
        Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.builder()
                .s(command.getId())
                .build());

    // 2) 삭제·복원 상태 변경에 사용되는 필드명 매핑
    Map<String, String> expressionAttributeNames = new HashMap<>();

    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_ID),
        ProductDdbSchema.FIELD_ID);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_USER_SUB),
        ProductDdbSchema.FIELD_USER_SUB);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_STATUS),
        ProductDdbSchema.FIELD_STATUS);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_UPDATED_AT),
        ProductDdbSchema.FIELD_UPDATED_AT);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(
            ProductDdbSchema.FIELD_STATUS_CREATED_AT),
        ProductDdbSchema.FIELD_STATUS_CREATED_AT);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_SEARCHABLE),
        ProductDdbSchema.FIELD_SEARCHABLE);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_VER),
        ProductDdbSchema.FIELD_VER);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(
            ProductDdbSchema.FIELD_PREVIOUS_STATUS),
        ProductDdbSchema.FIELD_PREVIOUS_STATUS);

    // 3) 조건식과 상태 변경식에서 사용되는 값 매핑
    Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();

    expressionAttributeValues.put(
        ProductDdbExpressions.valueUserSub(),
        AttributeValue.builder()
            .s(command.getUserSub())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueExpectedStatus(),
        AttributeValue.builder()
            .s(command.getExpectedStatus().name())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueExpectedVer(),
        AttributeValue.builder()
            .n(Long.toString(command.getExpectedVer()))
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueStatus(),
        AttributeValue.builder()
            .s(command.getTargetStatus().name())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueUpdatedAt(),
        AttributeValue.builder()
            .n(Long.toString(now.toEpochMilli()))
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueStatusCreatedAt(),
        AttributeValue.builder()
            .s(command.getStatusCreatedAt())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueSearchable(),
        AttributeValue.builder()
            .bool(command.isSearchable())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueOne(),
        AttributeValue.builder()
            .n("1")
            .build());

    // 4) 삭제·복원 요청에 따라 UpdateExpression 선택
    String updateExpression;

    if (command.isRestore()) {
      // 복원 시 이전 상태 필드를 제거하고,
      // Command의 targetStatus로 상품 상태를 복구
      updateExpression = ProductDdbExpressions.updateRestore();
    } else {
      // 삭제 시 현재 상태를 previousStatus로 보존
      expressionAttributeValues.put(
          ProductDdbExpressions.valuePreviousStatus(),
          AttributeValue.builder()
              .s(command.getPreviousStatus().name())
              .build());

      updateExpression = ProductDdbExpressions.updateSoftDelete();
    }

    // 5) 소유자·현재 상태·버전이 모두 일치할 때만 상품 상태 변경
    return Update.builder()
        .tableName(productTable)
        .key(key)
        .conditionExpression(
            ProductDdbExpressions.conditionExistsOwnerStatusAndVer())
        .updateExpression(updateExpression)
        .expressionAttributeNames(expressionAttributeNames)
        .expressionAttributeValues(expressionAttributeValues)
        .build();
  }

  public static <T> List<T> safeList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  private static String statusCountAttributeName(ProductStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case ON_SALE -> ProductDdbSchema.FIELD_ON_SALE_COUNT;
      case COMING_SOON -> ProductDdbSchema.FIELD_COMING_SOON_COUNT;
      case SOLD_OUT -> ProductDdbSchema.FIELD_SOLD_OUT_COUNT;
      case REVIEW_PENDING -> ProductDdbSchema.FIELD_REVIEW_PENDING_COUNT;
      case REJECTED -> ProductDdbSchema.FIELD_REJECTED_COUNT;
      case DELETED -> ProductDdbSchema.FIELD_DELETED_COUNT;
      case ACTIVE -> ProductDdbSchema.FIELD_ACTIVE_COUNT;
      case SALE_ENDED -> null;
    };
  }
}
