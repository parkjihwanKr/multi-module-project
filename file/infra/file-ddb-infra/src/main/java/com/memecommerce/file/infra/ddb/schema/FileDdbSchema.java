package com.memecommerce.file.infra.ddb.schema;

public final class FileDdbSchema {

  private FileDdbSchema() {}

  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_FILE_ID = "fileId";
  public static final String FIELD_PUB_ID = "pubId";
  public static final String FIELD_FILE_TYPE = "fileType";
  public static final String FIELD_BUCKET = "bucket";
  public static final String FIELD_KEY = "key";
  public static final String FIELD_CONTENT_TYPE = "contentType";
  public static final String FIELD_SIZE = "size";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_NICKNAME = "nickname";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_ID = "id";

  public static final String PUB_ID_CREATED_AT_INDEX = "pubId-createdAt-index";

  public static final int BATCH_WRITE_SIZE = 25;
  public static final int BATCH_GET_SIZE = 100;
}
