package com.memecommerce.promotion.infra.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PromotionTxnRequestMapperTest {

  @Test
  void finalApprovalApprovesBothStoredImagesWithoutLosingMetadata() {
    var now = Instant.parse("2026-10-26T00:00:00Z");
    var pending = software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromM(java.util.Map.of(
        "key", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("mobile.png"),
        "status", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("PENDING")));
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate("table",
        PatchPromotionCommand.approveFinal("promotion-1", draftPromotion(), true, null, null),
        now, PromotionStatus.REQUESTER_APPROVED);
    var approved = PromotionTxnRequestMapper.approveImages(update,
        java.util.Map.of("imageRef", pending, "mobileImageRef", pending), now);
    for (String field : java.util.List.of("imageRef", "mobileImageRef")) {
      assertEquals("APPROVED", approved.expressionAttributeValues().get(":" + field).m().get("status").s());
      assertEquals("mobile.png", approved.expressionAttributeValues().get(":" + field).m().get("key").s());
    }
  }

  @Test
  void approvalUpdateRequiresDraftSubmittedAndWritesPaymentPending() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable", PatchPromotionCommand.approve("promotion-1", draftPromotion()),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.DRAFT_SUBMITTED);

    assertTrue(update.conditionExpression().contains(PromotionDdbExpressions.NAME_STATUS));
    assertEquals("DRAFT_SUBMITTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS).s());
    assertEquals("PAYMENT_PENDING",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
  }

  @Test
  void rejectionSummaryTransitionMovesDraftCountToRejectedCount() {
    var update = PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
        "PromotionTable", "seller-1", PromotionStatus.DRAFT_SUBMITTED,
        PromotionStatus.DRAFT_REJECTED, Instant.parse("2026-09-01T00:00:00Z"));

    assertTrue(update.updateExpression().contains("- :one"));
    assertTrue(update.updateExpression().contains("+ :one"));
  }

  @Test
  void rejectionUpdateRequiresDraftSubmittedAndWritesDraftRejected() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.reject(
            "promotion-1", "ADMIN_REJECTED", "seller-1", PromotionStatus.DRAFT_SUBMITTED),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.DRAFT_SUBMITTED);

    assertTrue(update.conditionExpression().contains(PromotionDdbExpressions.NAME_STATUS));
    assertEquals("DRAFT_SUBMITTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS).s());
    assertEquals("DRAFT_REJECTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
  }

  @Test
  void draftPatchAllowsOnlySubmittedOrRejectedDraftAndKeepsCancelReasonUntouched() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.patchDraft(
            "seller-1", "promotion-1", "title", null, null, null, null),
        Instant.parse("2026-09-01T00:00:00Z"), null);

    assertTrue(update.conditionExpression().contains(" OR "));
    assertEquals("DRAFT_SUBMITTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_DRAFT_SUBMITTED).s());
    assertEquals("DRAFT_REJECTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_DRAFT_REJECTED).s());
    assertTrue(!update.updateExpression().contains("REMOVE"));
    assertTrue(!update.expressionAttributeNames().containsKey(PromotionDdbExpressions.NAME_CANCEL_REASON));
  }

  @Test
  void finalApprovalOmitsNullRejectReasonFromDynamoDbExpressions() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.approveFinal(
            "promotion-1", requesterApprovedPromotion(), true, null, null),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.REQUESTER_APPROVED);

    assertTrue(!update.updateExpression().contains(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertTrue(!update.expressionAttributeNames().containsKey(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertTrue(!update.expressionAttributeValues().containsKey(PromotionDdbExpressions.VALUE_REJECT_REASON));
    assertTrue(!update.updateExpression().contains(PromotionDdbExpressions.NAME_REJECT_REASON_DETAIL));
    assertTrue(!update.expressionAttributeNames()
        .containsKey(PromotionDdbExpressions.NAME_REJECT_REASON_DETAIL));
    assertTrue(!update.expressionAttributeValues()
        .containsKey(PromotionDdbExpressions.VALUE_REJECT_REASON_DETAIL));
  }

  @Test
  void finalRejectionWritesRejectReasonToDynamoDbExpressions() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.approveFinal(
            "promotion-1", requesterApprovedPromotion(), false,
            "ADMIN_IMAGE_POLICY_VIOLATION", "이미지 정책을 위반했습니다."),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.REQUESTER_APPROVED);

    assertTrue(update.updateExpression().contains(PromotionDdbExpressions.NAME_REJECT_REASON));
    assertEquals("ADMIN_IMAGE_POLICY_VIOLATION",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_REJECT_REASON).s());
    assertEquals("이미지 정책을 위반했습니다.",
        update.expressionAttributeValues()
            .get(PromotionDdbExpressions.VALUE_REJECT_REASON_DETAIL).s());
  }

  @Test
  void requesterFinalApprovalRequiresFinalsPendingAndWritesRequesterApproved() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.approveRequesterFinal(
            "promotion-1", finalsPendingPromotion(), true, null, null),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.FINALS_REQUESTER_PENDING);

    assertEquals("FINALS_REQUESTER_PENDING",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS).s());
    assertEquals("REQUESTER_APPROVED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
  }

  @Test
  void requesterFinalApprovalDoesNotSendUnusedSummaryCounterValues() {
    var update = PromotionTxnRequestMapper.buildPromotionSummaryStatusTransitionUpdate(
        "PromotionTable", "seller-1", PromotionStatus.FINALS_REQUESTER_PENDING,
        PromotionStatus.REQUESTER_APPROVED, Instant.parse("2026-09-01T00:00:00Z"));

    assertEquals("SET #updatedAt = :updatedAt", update.updateExpression());
    assertTrue(!update.expressionAttributeValues().containsKey(PromotionDdbExpressions.VALUE_ZERO));
    assertTrue(!update.expressionAttributeValues().containsKey(PromotionDdbExpressions.VALUE_ONE));
  }

  @Test
  void requesterFinalRejectionStoresRequesterRejectReason() {
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable",
        PatchPromotionCommand.approveRequesterFinal(
            "promotion-1", finalsPendingPromotion(), false,
            "REQUESTER_IMAGE_NOT_APPROVED", "이미지 수정을 요청합니다."),
        Instant.parse("2026-09-01T00:00:00Z"), PromotionStatus.FINALS_REQUESTER_PENDING);

    assertEquals("FINALS_REQUESTER_REJECTED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
    assertEquals("REQUESTER_IMAGE_NOT_APPROVED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_REJECT_REASON).s());
  }

  @Test
  void refundUpdateUsesCurrentComingSoonStatusAsConditionalTransitionSource() {
    Promotion before = comingSoonPromotion();
    var update = PromotionTxnRequestMapper.buildPatchPromotionUpdate(
        "PromotionTable", PatchPromotionCommand.refund("USER_REQUESTED", before),
        Instant.parse("2026-09-01T00:00:00Z"), before.getStatus());

    assertEquals("COMING_SOON",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_EXPECTED_STATUS).s());
    assertEquals("CANCELLED",
        update.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_STATUS).s());
  }

  private static Promotion draftPromotion() {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(PromotionStatus.DRAFT_SUBMITTED)
        .title("title").description("description").promotionFee(BigDecimal.ONE)
        .startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build();
  }

  private static Promotion requesterApprovedPromotion() {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(PromotionStatus.REQUESTER_APPROVED)
        .title("title").description("description").promotionFee(BigDecimal.ONE)
        .startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build();
  }

  private static Promotion finalsPendingPromotion() {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(PromotionStatus.FINALS_REQUESTER_PENDING)
        .title("title").description("description").promotionFee(BigDecimal.ONE)
        .startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build();
  }

  private static Promotion comingSoonPromotion() {
    Instant now = Instant.parse("2026-09-01T00:00:00Z");
    return Promotion.builder().id("promotion-1").userSub("seller-1")
        .targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .type(PromotionType.MAIN_BANNER).status(PromotionStatus.COMING_SOON)
        .title("title").description("description").promotionFee(BigDecimal.ONE)
        .startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build();
  }
}
