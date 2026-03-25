package com.memecommerce.emoji.infra.constants;

public final class EmojiDdbConstants {
  // 1) 테이블 키 속성
  public static final String PK = "pk";
  public static final String SK = "sk";

  // 2) 전체 목록 최신순/오래된순 조회용 GSI
  public static final String INDEX_ALL_BY_CREATED_AT = "gsi1";
  public static final String GSI1_PK = "gsi1Pk";
  public static final String GSI1_SK = "gsi1Sk";

  // 3) 내 이모지 최신순/오래된순 조회용 GSI
  public static final String INDEX_OWNER_BY_CREATED_AT = "gsi2";
  public static final String GSI2_PK = "gsi2Pk";
  public static final String GSI2_SK = "gsi2Sk";

  // 4) GSI 파티션 키 값
  public static final String KEY_ALL = "EMOJI";
  public static final String KEY_OWNER_PREFIX = "OWNER#";

  // 5) Expression alias
  public static final String NAME_GSI1_PK = "#gsi1Pk";
  public static final String NAME_GSI2_PK = "#gsi2Pk";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_ID = "#id";
  public static final String NAME_NAME = "#name";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_OWNER_SUB = "#ownerSub";
  public static final String NAME_PRIMARY_IMAGE_KEY = "#primaryImageKey";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_IS_DELETED = "#isDeleted";

  // 6) Expression value key
  public static final String VALUE_GSI1_PK = ":gsi1Pk";
  public static final String VALUE_GSI2_PK = ":gsi2Pk";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_IS_DELETED = ":isDeleted";

  // 7) Projection expression
  public static final String PROJECTION_SUMMARY =
      "#id, #name, #description, #ownerSub, #status, #primaryImageKey, #createdAt";

  private EmojiDdbConstants() {}
}