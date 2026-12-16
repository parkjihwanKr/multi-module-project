package com.memecommerce.order.infra.ddb.constants;

public class OrderIndexHint {
  private OrderIndexHint() {}

  public static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";
  public static final String ORDERED_SUB_TARGET_ID_INDEX = "orderedSubTargetIdIndex";
  public static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";
  public static final String ITEM_OWNER_SUB_INDEX = "itemOwnerSubIndex";
  public static final String TARGET_ID_PAID_AT_INDEX = "targetIdPaidAtIndex";
}
