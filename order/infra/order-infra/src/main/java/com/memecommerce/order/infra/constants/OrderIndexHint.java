package com.memecommerce.order.infra.constants;

public class OrderIndexHint {
  private OrderIndexHint(){}
  public static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";
  public static final String ORDERED_SUB_PRODUCT_ID_INDEX = "orderedSubProductIdIndex";
  public static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";
  public static final String PRODUCT_OWNER_SUB_INDEX = "productOwnerSubIndex";
  public static final String PRODUCT_ID_PAID_AT_INDEX = "productIdPaidAtIndex";
}
