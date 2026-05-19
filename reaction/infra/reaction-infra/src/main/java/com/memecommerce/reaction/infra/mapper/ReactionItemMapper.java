package com.memecommerce.reaction.infra.mapper;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class ReactionItemMapper {
  private ReactionItemMapper(){}

  public static Map<String, AttributeValue> toItem(Reaction reaction){
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, ReactionDdbConstants.FIELD_ID, reaction.getId());
    putString(item, ReactionDdbConstants.FIELD_TARGET_ID, reaction.getTargetId());
    putString(
        item,
        ReactionDdbConstants.FIELD_TARGET_TYPE,
        reaction.getTargetType() == null ? null : reaction.getTargetType().getCode());
    putString(item, ReactionDdbConstants.FIELD_TARGET_KEY, reaction.getTargetKey());
    putString(item, ReactionDdbConstants.FIELD_REACTION_KEY, reaction.getReactionKey());
    putString(item, ReactionDdbConstants.FIELD_USER_SUB, reaction.getUserSub());
    putString(
        item,
        ReactionDdbConstants.FIELD_EMOJI_TYPE,
        reaction.getEmojiType() == null ? null : reaction.getEmojiType().getCode());
    putString(item, ReactionDdbConstants.FIELD_REACTION_EMOJI_ID, reaction.getReactionEmojiId());
    putInstant(item, ReactionDdbConstants.FIELD_CREATED_AT, reaction.getCreatedAt());
    putInstant(item, ReactionDdbConstants.FIELD_UPDATED_AT, reaction.getUpdatedAt());
    putLong(item, ReactionDdbConstants.FIELD_VER, reaction.getVer());
    return item;
  }

  public static Reaction toDomain(Map<String, AttributeValue> attributes){
    if (attributes == null || attributes.isEmpty()) {
      return null;
    }

    return Reaction.Builder.builder()
        .id(stringValue(attributes, ReactionDdbConstants.FIELD_ID))
        .targetId(stringValue(attributes, ReactionDdbConstants.FIELD_TARGET_ID))
        .targetType(stringValue(attributes, ReactionDdbConstants.FIELD_TARGET_TYPE))
        .targetKey(stringValue(attributes, ReactionDdbConstants.FIELD_TARGET_KEY))
        .reactionKey(stringValue(attributes, ReactionDdbConstants.FIELD_REACTION_KEY))
        .userSub(stringValue(attributes, ReactionDdbConstants.FIELD_USER_SUB))
        .emojiType(stringValue(attributes, ReactionDdbConstants.FIELD_EMOJI_TYPE))
        .reactionEmojiId(stringValue(attributes, ReactionDdbConstants.FIELD_REACTION_EMOJI_ID))
        .createdAt(instantValue(attributes, ReactionDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantValue(attributes, ReactionDdbConstants.FIELD_UPDATED_AT))
        .ver(longValue(attributes, ReactionDdbConstants.FIELD_VER))
        .build();
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null) {
      item.put(key, AttributeValue.fromS(value));
    }
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
    }
  }

  private static void putLong(Map<String, AttributeValue> item, String key, Long value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value)));
    }
  }

  private static String stringValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.n() == null ? null : Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  private static Long longValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.n() == null ? null : Long.parseLong(value.n());
  }
}
