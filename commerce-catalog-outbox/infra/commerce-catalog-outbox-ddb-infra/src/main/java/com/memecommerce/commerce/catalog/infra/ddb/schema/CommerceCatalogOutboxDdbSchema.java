package com.memecommerce.commerce.catalog.infra.ddb.schema;

public class CommerceCatalogOutboxDdbSchema {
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
}
