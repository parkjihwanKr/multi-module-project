package com.memecommerce.reaction.domain.factory;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import java.time.Instant;
import java.util.UUID;

public class ReactionFactory {
  public Reaction of(
      String targetId, ReactionTargetType targetType, ReactionEmojiType emojiType,
      String reactionEmojiId, String sub, Instant now){
    return Reaction.Builder.builder()
        .id(generateId())
        .targetId(targetId)
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .createdAt(now)
        .updatedAt(now)
        .targetType(targetType)
        .targetKey(generateTargetKey(targetType, targetId))
        .reactionKey(generateReactionKey(targetType, targetId, sub, emojiType, reactionEmojiId))
        .userSub(sub)
        .build();
  }

  public Reaction patchEmoji(
      Reaction before,
      ReactionEmojiType emojiType,
      String reactionEmojiId,
      Instant now) {
    return before.toBuilder()
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .reactionKey(generateReactionKey(
            before.getTargetType(),
            before.getTargetId(),
            before.getUserSub(),
            emojiType,
            reactionEmojiId))
        .updatedAt(now)
        .build();
  }

  private static String generateId(){
    return UUID.randomUUID().toString();
  }

  private static String generateReactionKey(
      ReactionTargetType targetType,
      String targetId,
      String sub,
      ReactionEmojiType emojiType,
      String reactionEmojiId){
    return targetType.getCode()
        + "#"
        + targetId
        + "#"
        + sub
        + "#"
        + emojiType.getCode()
        + "#"
        + reactionEmojiId;
  }

  private static String generateTargetKey(
      ReactionTargetType targetType, String targetId){
    return targetType.getCode() + "#" + targetId;
  }
}
