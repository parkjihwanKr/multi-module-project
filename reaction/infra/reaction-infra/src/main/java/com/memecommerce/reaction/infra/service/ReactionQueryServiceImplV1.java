package com.memecommerce.reaction.infra.service;

import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionQueryServiceImplV1 implements ReactionQueryServiceV1 {

  private final ReactionQueryRepositoryV1 queryRepository;

  @Override
  public boolean existsByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    return queryRepository.existsByTargetUserEmoji(
        targetType, targetId, userSub, emojiType, reactionEmojiId);
  }
}
