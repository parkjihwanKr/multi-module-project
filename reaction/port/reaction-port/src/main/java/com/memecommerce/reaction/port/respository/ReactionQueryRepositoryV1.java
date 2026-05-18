package com.memecommerce.reaction.port.respository;

import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.entity.Reaction;
import java.util.Optional;

public interface ReactionQueryRepositoryV1 {
  Optional<Reaction> findByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId);

  boolean existsByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId);

  Optional<Reaction> findById(String id);
}
