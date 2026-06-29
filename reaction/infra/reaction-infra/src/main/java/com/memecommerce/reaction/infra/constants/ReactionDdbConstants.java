package com.memecommerce.reaction.infra.constants;

public class ReactionDdbConstants {
  private ReactionDdbConstants(){}

  public static final String FIELD_ID = "id";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_KEY = "targetKey";
  public static final String FIELD_REACTION_KEY = "reactionKey";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_EMOJI_TYPE = "emojiType";
  public static final String FIELD_REACTION_EMOJI_ID = "reactionEmojiId";
  public static final String FIELD_ITEM_TYPE = "itemType";
  public static final String FIELD_COUNT = "count";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String TARGET_CREATED_AT_INDEX = "TargetCreatedAtIndex";
  public static final String REACTION_KEY_INDEX = "ReactionKeyIndex";

  public static final String ITEM_TYPE_TARGET_SUMMARY = "TARGET_SUMMARY";
  public static final String ITEM_TYPE_EMOJI_SUMMARY = "EMOJI_SUMMARY";
  public static final String ITEM_TYPE_UNIQUE_REACTION = "UNIQUE_REACTION";
  public static final String UNIQUE_REACTION_ID_PREFIX = "UNIQUE#";

  public static final String NAME_ID = "#id";
  public static final String NAME_TARGET_KEY = "#targetKey";
  public static final String NAME_TARGET_TYPE = "#targetType";
  public static final String NAME_TARGET_ID = "#targetId";
  public static final String NAME_REACTION_KEY = "#reactionKey";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_EMOJI_TYPE = "#emojiType";
  public static final String NAME_REACTION_EMOJI_ID = "#reactionEmojiId";
  public static final String NAME_ITEM_TYPE = "#itemType";
  public static final String NAME_COUNT = "#count";
  public static final String NAME_UPDATED_AT = "#updatedAt";

  public static final String VALUE_TARGET_KEY = ":targetKey";
  public static final String VALUE_TARGET_TYPE = ":targetType";
  public static final String VALUE_TARGET_ID = ":targetId";
  public static final String VALUE_REACTION_KEY = ":reactionKey";
  public static final String VALUE_USER_SUB = ":userSub";
  public static final String VALUE_EMOJI_TYPE = ":emojiType";
  public static final String VALUE_REACTION_EMOJI_ID = ":reactionEmojiId";
  public static final String VALUE_ITEM_TYPE = ":itemType";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_DELTA = ":delta";

  public static final String CONDITION_ID_NOT_EXISTS = "attribute_not_exists(#id)";
  public static final String CONDITION_ID_EXISTS = "attribute_exists(#id)";
  public static final String SUMMARY_ADD_EXPRESSION =
      "SET #itemType = :itemType, #targetKey = :targetKey, "
          + "#targetType = :targetType, #targetId = :targetId, #updatedAt = :updatedAt "
          + "ADD #count :delta";
  public static final String EMOJI_SUMMARY_ADD_EXPRESSION =
      "SET #itemType = :itemType, #targetKey = :targetKey, "
          + "#targetType = :targetType, #targetId = :targetId, "
          + "#emojiType = :emojiType, #reactionEmojiId = :reactionEmojiId, "
          + "#updatedAt = :updatedAt ADD #count :delta";
  public static final String TARGET_USER_SUB_KEY_CONDITION =
      "#targetKey = :targetKey AND #userSub = :userSub";
  public static final String REACTION_KEY_CONDITION =
      "#reactionKey = :reactionKey";
  public static final String EMOJI_FILTER =
      "#emojiType = :emojiType AND #reactionEmojiId = :reactionEmojiId";
}
