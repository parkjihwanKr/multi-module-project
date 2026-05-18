package com.memecommerce.reaction.port.service;

import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;

public interface ReactionQueryServiceV1 {
  boolean existsByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId);
}
