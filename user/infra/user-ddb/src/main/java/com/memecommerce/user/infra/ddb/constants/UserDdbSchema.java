package com.memecommerce.user.infra.ddb.constants;

public final class UserDdbSchema {

  private UserDdbSchema() {}

  public static final String ROLE_INDEX = "RoleIndex";
  public static final String NICKNAME_INDEX = "NicknameIndex";

  public static final String FIELD_SUB = "sub";
  public static final String FIELD_ID = "id";
  public static final String FIELD_EMAIL = "email";
  public static final String FIELD_PROVIDER_NAME = "providerName";
  public static final String FIELD_NICKNAME = "nickname";
  public static final String FIELD_PHONE_NUMBER = "phoneNumber";
  public static final String FIELD_ADDRESS = "address";
  public static final String FIELD_ROLE = "role";
  public static final String FIELD_PUB_ID = "pubId";
  public static final String FIELD_LAST_LOGIN_AT = "lastLoginAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_GENDER = "gender";
  public static final String FIELD_BIRTH_DATE = "birthDate";
  public static final String FIELD_AGE = "age";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_AGE_GROUP = "ageGroup";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_WITHDRAWAL_STATE = "withdrawalState";
  public static final String INDEX_WITHDRAWAL_STATE_UPDATED_AT = "WithdrawalStateUpdatedAtIndex";
  public static final String FIELD_DELETED = "deleted";

  public static final String OUTBOX_FIELD_ID = "outboxId";
  public static final String OUTBOX_FIELD_EVENT_TYPE = "eventType";
  public static final String OUTBOX_FIELD_USER_ID = "userId";
  public static final String OUTBOX_FIELD_USER_SUB = "userSub";
  public static final String OUTBOX_FIELD_PUB_ID = "pubId";
  public static final String OUTBOX_FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String OUTBOX_FIELD_OCCURRED_AT = "occurredAt";
}
