package com.memecommerce.product.contract.event;

public final class ProductEventTypes {
  public static final String TYPE_PRODUCT_OUTBOX = "PRODUCT_OUTBOX";
  public static final String PRODUCT_DRAFT_CREATED = "PRODUCT_DRAFT_CREATED";
  public static final String PRODUCT_APPROVED = "PRODUCT_APPROVED";
  public static final String PRODUCT_SALE_WINDOW_UPDATED = "PRODUCT_SALE_WINDOW_UPDATED";
  public static final String PRODUCT_REJECTED = "PRODUCT_REJECTED";

  private ProductEventTypes() {
  }
}
