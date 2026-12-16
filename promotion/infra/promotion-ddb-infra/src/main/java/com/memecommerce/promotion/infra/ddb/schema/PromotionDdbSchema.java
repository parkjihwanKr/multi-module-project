package com.memecommerce.promotion.infra.ddb.schema;

public final class PromotionDdbSchema {
  private PromotionDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_TARGET_NAME = "targetName";
  public static final String FIELD_TARGET_STATUS = "targetStatus";
  public static final String FIELD_TARGET_SALE_START_AT = "targetSaleStartAt";
  public static final String FIELD_TARGET_SALE_END_AT = "targetSaleEndAt";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PREVIOUS_STATUS = "previousStatus";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_REJECT_REASON = "rejectReason";
  public static final String FIELD_REJECT_REASON_DETAIL = "rejectReasonDetail";
  public static final String FIELD_REFUND_REASON = "refundReason";
  public static final String FIELD_IMAGE_REF = "imageRef";
  public static final String FIELD_MOBILE_IMAGE_REF = "mobileImageRef";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_PROMOTION_FEE = "promotionFee";
  public static final String FIELD_BEFORE_PROMOTION_VIEW_COUNT = "beforePromotionViewCount";
  public static final String FIELD_BEFORE_PROMOTION_ORDER_COUNT = "beforePromotionOrderCount";
  public static final String FIELD_AFTER_PROMOTION_VIEW_COUNT = "afterPromotionViewCount";
  public static final String FIELD_AFTER_PROMOTION_ORDER_COUNT = "afterPromotionOrderCount";
  public static final String FIELD_PERFORMANCE_STARTED_AT = "performanceStartedAt";
  public static final String FIELD_PERFORMANCE_ENDED_AT = "performanceEndedAt";
  public static final String FIELD_START_AT = "startAt";
  public static final String FIELD_END_AT = "endAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_TOTAL_COUNT = "totalCount";
  public static final String FIELD_VIEW_COUNT = "viewCount";
  public static final String FIELD_PAYMENT_PENDING_COUNT = "paymentPendingCount";
  public static final String FIELD_DRAFT_SUBMITTED_COUNT = "draftSubmittedCount";
  public static final String FIELD_COMING_SOON_COUNT = "scheduledCount";
  public static final String FIELD_ACTIVE_COUNT = "inProgressCount";
  public static final String FIELD_ENDED_COUNT = "endedCount";
  public static final String FIELD_DRAFT_REJECTED_COUNT = "draftRejectedCount";
  public static final String FIELD_DELETED_COUNT = "deletedCount";
  public static final String INDEX_USER_SUB_CREATED_AT = "UserSubCreatedAtIndex";
  public static final String INDEX_STATUS_START_AT = "StatusStartAtIndex";
  public static final String INDEX_UPDATED_AT = "UpdatedAtIndex";
}
