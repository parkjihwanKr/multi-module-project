package com.memecommerce.commerce.catalog.outbox.contract;

/**
 * Commerce Catalog Outbox 상태 저장 값 계약
 */
public final class CommerceCatalogOutboxStatusValue {

  public static final String PENDING = "PENDING";
  public static final String PROCESSING = "PROCESSING";
  public static final String PROCESSED = "PROCESSED";
  public static final String FAILED = "FAILED";

  private CommerceCatalogOutboxStatusValue() {
  }
}