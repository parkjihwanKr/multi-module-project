package com.memecommerce.file.infra.ddb.schema;

public final class FileOutboxDdbSchema {

  private FileOutboxDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_WORKFLOW_PAYLOAD = "workflowPayload";
  public static final String FIELD_EXPECTED_OBJECT_KEYS = "expectedObjectKeys";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_REASON = "reason";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_ATTEMPTS = "attempts";
  public static final String FIELD_NEXT_RETRY_AT = "nextRetryAt";
  public static final String FIELD_LAST_ERROR_MESSAGE = "lastErrorMessage";
  public static final String FIELD_TARGETS = "targets";
  public static final String FIELD_TARGET_PK = "pk";
  public static final String FIELD_TARGET_SK = "sk";

  public static final int SCAN_DEFAULT_LIMIT = 25;
}
