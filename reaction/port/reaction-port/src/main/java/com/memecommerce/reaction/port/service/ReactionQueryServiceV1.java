package com.memecommerce.reaction.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.result.ReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;
import java.util.Optional;

public interface ReactionQueryServiceV1 {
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

  Reaction getById(String id);
  PageResult<ReactionSummaryResult.EmojiCount> getSummaryPage(
      GetReactionSummaryPageQuery query);
}
