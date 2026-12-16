package com.memecommerce.promotion.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionRejectReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class PromotionTxnDdbAdapterV1Test {
  private static final Instant NOW = Instant.parse("2026-09-01T00:00:00Z");

  @Test
  void finalApprovalWritesOnlyStatusTransitionInOneTransaction() {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    PromotionTxnDdbAdapterV1 repository =
        repository(captured, promotionItem(PromotionStatus.COMING_SOON, null, null));

    Promotion result =
        repository.patch(
            PatchPromotionCommand.approveFinal(
                "promotion-1", requesterApprovedPromotion(), true, null, null),
            NOW);

    var promotionUpdate = captured.get().transactItems().get(0).update();
    assertEquals(2, captured.get().transactItems().size());
    assertEquals(
        "REQUESTER_APPROVED",
        promotionUpdate
            .expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS)
            .s());
    assertEquals(
        "COMING_SOON",
        promotionUpdate.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
    assertFalse(
        promotionUpdate.updateExpression().contains(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertFalse(
        promotionUpdate
            .expressionAttributeNames()
            .containsKey(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertEquals(PromotionStatus.COMING_SOON, result.getStatus());
    assertNull(result.getRejectReason());
  }

  @Test
  void finalRejectionWritesRejectReasonWithoutUnusedExpressionTokens() {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    PromotionTxnDdbAdapterV1 repository =
        repository(
            captured,
            promotionItem(
                PromotionStatus.FINALS_ADMIN_REJECTED,
                "ADMIN_IMAGE_POLICY_VIOLATION",
                "이미지 정책을 위반했습니다."));

    Promotion result =
        repository.patch(
            PatchPromotionCommand.approveFinal(
                "promotion-1",
                requesterApprovedPromotion(),
                false,
                "ADMIN_IMAGE_POLICY_VIOLATION",
                "이미지 정책을 위반했습니다."),
            NOW);

    var promotionUpdate = captured.get().transactItems().get(0).update();
    assertEquals(
        "FINALS_ADMIN_REJECTED",
        promotionUpdate.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
    assertTrue(
        promotionUpdate.updateExpression().contains(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertEquals(
        "ADMIN_IMAGE_POLICY_VIOLATION",
        promotionUpdate
            .expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_REJECT_REASON)
            .s());
    assertEquals(
        "이미지 정책을 위반했습니다.",
        promotionUpdate
            .expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_REJECT_REASON_DETAIL)
            .s());
    assertEquals(PromotionStatus.FINALS_ADMIN_REJECTED, result.getStatus());
    assertEquals(PromotionRejectReason.ADMIN_IMAGE_POLICY_VIOLATION, result.getRejectReason());
    assertEquals("이미지 정책을 위반했습니다.", result.getRejectReasonDetail());
  }

  @Test
  void requesterFinalApprovalWritesFinalsPendingToRequesterApprovedInOneTransaction() {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    PromotionTxnDdbAdapterV1 repository =
        repository(captured, promotionItem(PromotionStatus.REQUESTER_APPROVED, null, null));

    repository.patch(
        PatchPromotionCommand.approveRequesterFinal(
            "promotion-1", finalsPendingPromotion(), true, null, null),
        NOW);

    var promotionUpdate = captured.get().transactItems().get(0).update();
    assertEquals(
        "FINALS_REQUESTER_PENDING",
        promotionUpdate
            .expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS)
            .s());
    assertEquals(
        "REQUESTER_APPROVED",
        promotionUpdate.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
    assertEquals(2, captured.get().transactItems().size());
  }

  @Test
  void draftRejectionWritesDraftSubmittedToDraftRejectedAndSummaryTransitionInOneTransaction() {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    PromotionTxnDdbAdapterV1 repository =
        repository(captured, promotionItem(PromotionStatus.DRAFT_REJECTED, null, null));

    repository.patch(
        PatchPromotionCommand.reject(
            "promotion-1", "ADMIN_REJECTED", "seller-1", PromotionStatus.DRAFT_SUBMITTED),
        NOW);

    var promotionUpdate = captured.get().transactItems().get(0).update();
    assertEquals(2, captured.get().transactItems().size());
    assertEquals(
        "DRAFT_SUBMITTED",
        promotionUpdate
            .expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS)
            .s());
    assertEquals(
        "DRAFT_REJECTED",
        promotionUpdate.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
    assertTrue(
        promotionUpdate.updateExpression().contains(PromotionDdbExpressions.NAME_CANCEL_REASON));
  }

  private static PromotionTxnDdbAdapterV1 repository(
      AtomicReference<TransactWriteItemsRequest> captured, Map<String, AttributeValue> item) {
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                PromotionTxnDdbAdapterV1Test.class.getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("transactWriteItems".equals(method.getName())) {
                    captured.set((TransactWriteItemsRequest) args[0]);
                    return TransactWriteItemsResponse.builder().build();
                  }
                  if ("getItem".equals(method.getName())) {
                    return GetItemResponse.builder().item(item).build();
                  }
                  if ("serviceName".equals(method.getName())) {
                    return "DynamoDb";
                  }
                  return null;
                });
    return new PromotionTxnDdbAdapterV1("PromotionTable", client, new PromotionValidator());
  }

  private static Promotion requesterApprovedPromotion() {
    return Promotion.builder()
        .id("promotion-1")
        .userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1")
        .type(PromotionType.MAIN_BANNER)
        .status(PromotionStatus.REQUESTER_APPROVED)
        .title("title")
        .description("description")
        .promotionFee(BigDecimal.ONE)
        .startAt(NOW)
        .endAt(NOW.plusSeconds(3600))
        .createdAt(NOW)
        .updatedAt(NOW)
        .build();
  }

  private static Promotion finalsPendingPromotion() {
    return Promotion.builder()
        .id("promotion-1")
        .userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1")
        .type(PromotionType.MAIN_BANNER)
        .status(PromotionStatus.FINALS_REQUESTER_PENDING)
        .title("title")
        .description("description")
        .promotionFee(BigDecimal.ONE)
        .startAt(NOW)
        .endAt(NOW.plusSeconds(3600))
        .createdAt(NOW)
        .updatedAt(NOW)
        .build();
  }

  private static Map<String, AttributeValue> promotionItem(
      PromotionStatus status, String rejectReason, String rejectReasonDetail) {
    var item = new java.util.HashMap<String, AttributeValue>();
    item.put(PromotionDdbSchema.FIELD_ID, AttributeValue.fromS("promotion-1"));
    item.put(PromotionDdbSchema.FIELD_USER_SUB, AttributeValue.fromS("seller-1"));
    item.put(PromotionDdbSchema.FIELD_TARGET_TYPE, AttributeValue.fromS("PRODUCT"));
    item.put(PromotionDdbSchema.FIELD_TARGET_ID, AttributeValue.fromS("product-1"));
    item.put(PromotionDdbSchema.FIELD_TYPE, AttributeValue.fromS("MAIN_BANNER"));
    item.put(PromotionDdbSchema.FIELD_STATUS, AttributeValue.fromS(status.getCode()));
    item.put(PromotionDdbSchema.FIELD_PREVIOUS_STATUS, AttributeValue.fromS("REQUESTER_APPROVED"));
    item.put(PromotionDdbSchema.FIELD_PROMOTION_FEE, AttributeValue.fromN("1"));
    item.put(
        PromotionDdbSchema.FIELD_START_AT, AttributeValue.fromN(Long.toString(NOW.toEpochMilli())));
    item.put(
        PromotionDdbSchema.FIELD_END_AT,
        AttributeValue.fromN(Long.toString(NOW.plusSeconds(3600).toEpochMilli())));
    item.put(
        PromotionDdbSchema.FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(NOW.toEpochMilli())));
    item.put(
        PromotionDdbSchema.FIELD_UPDATED_AT,
        AttributeValue.fromN(Long.toString(NOW.toEpochMilli())));
    if (rejectReason != null) {
      item.put(PromotionDdbSchema.FIELD_REJECT_REASON, AttributeValue.fromS(rejectReason));
    }
    if (rejectReasonDetail != null) {
      item.put(
          PromotionDdbSchema.FIELD_REJECT_REASON_DETAIL, AttributeValue.fromS(rejectReasonDetail));
    }
    return item;
  }
}
