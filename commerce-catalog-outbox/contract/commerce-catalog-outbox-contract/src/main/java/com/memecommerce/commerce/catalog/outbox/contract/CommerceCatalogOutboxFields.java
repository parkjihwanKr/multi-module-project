package com.memecommerce.commerce.catalog.outbox.contract;

/**
 * Commerce Catalog Outbox 저장 필드 계약
 */
public final class CommerceCatalogOutboxFields {

  public static final String FIELD_ID = "id";
  public static final String FIELD_SOURCE_TYPE = "sourceType";
  public static final String FIELD_SOURCE_ID = "sourceId";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_PAYLOAD = "payload";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_RETRY_COUNT = "retryCount";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_AVAILABLE_AT = "availableAt";
  public static final String FIELD_PROCESSED_AT = "processedAt";
  public static final String FIELD_FAILED_REASON = "failedReason";

  private CommerceCatalogOutboxFields() {
  }
}