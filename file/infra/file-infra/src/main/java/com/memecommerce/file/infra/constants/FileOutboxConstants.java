package com.memecommerce.file.infra.constants;

public class FileOutboxConstants {
  public static final String ATTR_ID = "id";                // PK
  public static final String ATTR_STATUS = "status";        // PENDING/PROCESSING/DONE/FAILED
  public static final String ATTR_USER_SUB = "userSub";
  public static final String ATTR_PK_LIST = "pkList";       // List<String>
  public static final String ATTR_SK_LIST = "skList";       // List<String>
  public static final String ATTR_REASON = "reason";        // PRODUCT_CREATE_FAILED
  public static final String ATTR_CREATED_AT = "createdAt"; // epoch milli (Number)
  public static final String ATTR_ATTEMPTS = "attempts";    // Number
  public static final String ATTR_NEXT_RETRY_AT = "nextRetryAt";           // epoch milli (Number)
  public static final String ATTR_LAST_ERROR_MESSAGE = "lastErrorMessage"; // String

}
