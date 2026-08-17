package com.memecommerce.notification.infra.constants;

import java.util.Map;

public final class NotificationDdbConstants {
  private NotificationDdbConstants() {}

  public static final String TARGET_KEY_CREATED_AT_INDEX = "TargetKeyCreatedAtIndex";
  public static final String FIELD_ID = "id";
  public static final String FIELD_SOURCE_EVENT_ID = "sourceEventId";
  public static final String FIELD_SOURCE_DOMAIN = "sourceDomain";
  public static final String FIELD_SOURCE_AGGREGATE_TYPE = "sourceAggregateType";
  public static final String FIELD_SOURCE_AGGREGATE_ID = "sourceAggregateId";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_CATEGORY = "category";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_SEVERITY = "severity";
  public static final String FIELD_AUDIENCE_TYPE = "audienceType";
  public static final String FIELD_SENDER_AUDIENCE_TYPE = "senderAudienceType";
  public static final String FIELD_CHANNEL = "channel";
  public static final String FIELD_TARGET_KEY = "targetKey";
  public static final String FIELD_SENDER_KEY = "senderKey";
  public static final String FIELD_CHANNEL_TARGET = "channelTarget";
  public static final String FIELD_BROADCAST_ID = "broadcastId";
  public static final String FIELD_TEMPLATE_CODE = "templateCode";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_MESSAGE = "message";
  public static final String FIELD_DEDUPE_KEY = "dedupeKey";
  public static final String FIELD_METADATA_JSON = "metadataJson";
  public static final String FIELD_PAYLOAD_JSON = "payloadJson";
  public static final String FIELD_OCCURRED_AT = "occurredAt";
  public static final String FIELD_SCHEDULED_AT = "scheduledAt";
  public static final String FIELD_DELIVERED_AT = "deliveredAt";
  public static final String FIELD_READ_AT = "readAt";
  public static final String FIELD_IS_READ = "isRead";
  public static final String FIELD_EXPIRES_AT = "expiresAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_SUB = "sub";

  public static final String NAME_ID = "#id";
  public static final String NAME_SOURCE_EVENT_ID = "#sourceEventId";
  public static final String NAME_SOURCE_DOMAIN = "#sourceDomain";
  public static final String NAME_SOURCE_AGGREGATE_TYPE = "#sourceAggregateType";
  public static final String NAME_SOURCE_AGGREGATE_ID = "#sourceAggregateId";
  public static final String NAME_EVENT_TYPE = "#eventType";
  public static final String NAME_CATEGORY = "#category";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_SEVERITY = "#severity";
  public static final String NAME_AUDIENCE_TYPE = "#audienceType";
  public static final String NAME_SENDER_AUDIENCE_TYPE = "#senderAudienceType";
  public static final String NAME_CHANNEL = "#channel";
  public static final String NAME_TARGET_KEY = "#targetKey";
  public static final String NAME_SENDER_KEY = "#senderKey";
  public static final String NAME_CHANNEL_TARGET = "#channelTarget";
  public static final String NAME_BROADCAST_ID = "#broadcastId";
  public static final String NAME_TEMPLATE_CODE = "#templateCode";
  public static final String NAME_TITLE = "#title";
  public static final String NAME_MESSAGE = "#message";
  public static final String NAME_DEDUPE_KEY = "#dedupeKey";
  public static final String NAME_METADATA_JSON = "#metadataJson";
  public static final String NAME_PAYLOAD_JSON = "#payloadJson";
  public static final String NAME_OCCURRED_AT = "#occurredAt";
  public static final String NAME_SCHEDULED_AT = "#scheduledAt";
  public static final String NAME_DELIVERED_AT = "#deliveredAt";
  public static final String NAME_READ_AT = "#readAt";
  public static final String NAME_IS_READ = "#isRead";
  public static final String NAME_EXPIRES_AT = "#expiresAt";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_SUB = "#sub";

  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_IS_DELETED = ":isDeleted";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_DELETED_AT = ":deletedAt";
  public static final String VALUE_VER_INC = ":verInc";
  public static final String VALUE_TITLE = ":title";
  public static final String VALUE_MESSAGE = ":message";
  public static final String VALUE_READ_AT = ":readAt";
  public static final String VALUE_DELIVERED_AT = ":deliveredAt";
  public static final String VALUE_NULL = ":null";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_TRUE = ":true";
  public static final String VALUE_SUB = ":sub";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_TARGET = ":target";
  public static final String VALUE_EXPECTED = ":expected";
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_PROCESSING = ":processing";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + FIELD_ID + ")";
  public static final String CONDITION_ATTRIBUTE_EXISTS_ID =
      "attribute_exists(" + NAME_ID + ")";
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_READ_AT =
      "attribute_not_exists(" + NAME_READ_AT + ")";
  public static final String CONDITION_NOT_DELETED =
      "(" + NAME_IS_DELETED + " = " + VALUE_FALSE + " OR attribute_not_exists(" + NAME_IS_DELETED + "))";
  public static final String CONDITION_SOFT_DELETE_BY_SUB =
      CONDITION_ATTRIBUTE_EXISTS_ID + " AND " + NAME_SUB + " = " + VALUE_SUB + " AND " + CONDITION_NOT_DELETED;
  public static final String CONDITION_MARK_READ_IF_UNREAD =
      CONDITION_ATTRIBUTE_EXISTS_ID + " AND "
          + "(attribute_not_exists(" + NAME_IS_READ + ") OR "
          + NAME_IS_READ + " = " + VALUE_FALSE + ") AND "
          + CONDITION_ATTRIBUTE_NOT_EXISTS_READ_AT;
  public static final String CONDITION_STATUS_EQUALS_EXPECTED =
      CONDITION_ATTRIBUTE_EXISTS_ID + " AND " + NAME_STATUS + " = " + VALUE_EXPECTED;
  public static final String CONDITION_CANCELLED_IF_DELETED =
      CONDITION_ATTRIBUTE_EXISTS_ID + " AND " + NAME_IS_DELETED + " = " + VALUE_TRUE
          + " AND (" + NAME_STATUS + " = " + VALUE_PENDING + " OR "
          + NAME_STATUS + " = " + VALUE_PROCESSING + ")";

  public static final Map<String, String> CREATE_EXPRESSION_ATTRIBUTE_NAMES = Map.ofEntries(
      Map.entry(NAME_ID, FIELD_ID),
      Map.entry(NAME_SOURCE_EVENT_ID, FIELD_SOURCE_EVENT_ID),
      Map.entry(NAME_SOURCE_DOMAIN, FIELD_SOURCE_DOMAIN),
      Map.entry(NAME_SOURCE_AGGREGATE_TYPE, FIELD_SOURCE_AGGREGATE_TYPE),
      Map.entry(NAME_SOURCE_AGGREGATE_ID, FIELD_SOURCE_AGGREGATE_ID),
      Map.entry(NAME_EVENT_TYPE, FIELD_EVENT_TYPE),
      Map.entry(NAME_CATEGORY, FIELD_CATEGORY),
      Map.entry(NAME_STATUS, FIELD_STATUS),
      Map.entry(NAME_SEVERITY, FIELD_SEVERITY),
      Map.entry(NAME_AUDIENCE_TYPE, FIELD_AUDIENCE_TYPE),
      Map.entry(NAME_SENDER_AUDIENCE_TYPE, FIELD_SENDER_AUDIENCE_TYPE),
      Map.entry(NAME_CHANNEL, FIELD_CHANNEL),
      Map.entry(NAME_TARGET_KEY, FIELD_TARGET_KEY),
      Map.entry(NAME_SENDER_KEY, FIELD_SENDER_KEY),
      Map.entry(NAME_CHANNEL_TARGET, FIELD_CHANNEL_TARGET),
      Map.entry(NAME_BROADCAST_ID, FIELD_BROADCAST_ID),
      Map.entry(NAME_TEMPLATE_CODE, FIELD_TEMPLATE_CODE),
      Map.entry(NAME_TITLE, FIELD_TITLE),
      Map.entry(NAME_MESSAGE, FIELD_MESSAGE),
      Map.entry(NAME_DEDUPE_KEY, FIELD_DEDUPE_KEY),
      Map.entry(NAME_METADATA_JSON, FIELD_METADATA_JSON),
      Map.entry(NAME_PAYLOAD_JSON, FIELD_PAYLOAD_JSON),
      Map.entry(NAME_OCCURRED_AT, FIELD_OCCURRED_AT),
      Map.entry(NAME_SCHEDULED_AT, FIELD_SCHEDULED_AT),
      Map.entry(NAME_DELIVERED_AT, FIELD_DELIVERED_AT),
      Map.entry(NAME_READ_AT, FIELD_READ_AT),
      Map.entry(NAME_IS_READ, FIELD_IS_READ),
      Map.entry(NAME_EXPIRES_AT, FIELD_EXPIRES_AT),
      Map.entry(NAME_CREATED_AT, FIELD_CREATED_AT),
      Map.entry(NAME_UPDATED_AT, FIELD_UPDATED_AT),
      Map.entry(NAME_IS_DELETED, FIELD_IS_DELETED),
      Map.entry(NAME_DELETED_AT, FIELD_DELETED_AT),
      Map.entry(NAME_VER, FIELD_VER)
  );

  public static final String SET_STATUS_DATE_NOW =
      "SET " + NAME_STATUS + " = " + VALUE_TARGET + ", "
          + NAME_UPDATED_AT + " = " + VALUE_NOW + ", "
          + NAME_DELIVERED_AT + " = " + VALUE_NOW;
  public static final String SET_STATUS_UPDATED_AT_NOW =
      "SET " + NAME_STATUS + " = " + VALUE_TARGET + ", "
          + NAME_UPDATED_AT + " = " + VALUE_NOW;
  public static final String SET_READ_AT_UPDATED_AT_NOW =
      "SET " + NAME_IS_READ + " = " + VALUE_TRUE + ", "
          + NAME_READ_AT + " = " + VALUE_NOW + ", "
          + NAME_UPDATED_AT + " = " + VALUE_NOW;
  public static final String SET_SOFT_DELETE_NOW =
      "SET " + NAME_IS_DELETED + " = " + VALUE_TRUE + ", "
          + NAME_DELETED_AT + " = " + VALUE_DELETED_AT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
}
