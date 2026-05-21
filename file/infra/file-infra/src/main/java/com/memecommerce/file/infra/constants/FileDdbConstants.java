package com.memecommerce.file.infra.constants;

public class FileDdbConstants {
  private FileDdbConstants(){}

  public static final String PK = "userSub";
  public static final String SK = "fileId";
  public static final String PUB_ID = "pubId";
  public static final String FILE_TYPE = "fileType";
  public static final String BUCKET = "bucket";
  public static final String KEY = "key";
  public static final String CONTENT_TYPE = "contentType";
  public static final String SIZE = "size";
  public static final String CREATED_AT = "createdAt";
  public static final String NICKNAME = "nickname";
  public static final String IS_DELETED = "isDeleted";
  public static final String PRODUCT_ID = "productId";
  public static final String DELETED_AT = "deletedAt";
  public static final String FIELD_ID = "id";
  public static final int BATCH_WRITE_SIZE = 25;
  public static final int BATCH_GET_SIZE = 100;

  public static final String NAME_PK = "#pk";
  public static final String NAME_SK = "#sk";
  public static final String NAME_KEY = "#key";
  public static final String NAME_PUB_ID = "#pubId";

  public static final String VALUE_PK = ":pk";
  public static final String VALUE_SK_PREFIX = ":skPrefix";
  public static final String VALUE_PUB_ID = ":pubId";
  public static final String VALUE_PREFIX = ":prefix";

  public static final String KEY_CONDITION_PK = NAME_PK + " = " + VALUE_PK;
  public static final String KEY_CONDITION_PK_AND_SK_BEGINS_WITH =
      NAME_PK + " = " + VALUE_PK + " AND begins_with(" + NAME_SK + ", " + VALUE_SK_PREFIX + ")";
  public static final String KEY_CONDITION_PUB_ID = NAME_PUB_ID + " = " + VALUE_PUB_ID;
  public static final String FILTER_KEY_BEGINS_WITH_PREFIX =
      "begins_with(" + NAME_KEY + ", " + VALUE_PREFIX + ")";
  public static final String FILTER_KEY_IN_FORMAT = NAME_KEY + " IN (%s)";
}
