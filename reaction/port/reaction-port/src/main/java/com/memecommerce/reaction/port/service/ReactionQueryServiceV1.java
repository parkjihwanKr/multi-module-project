package com.memecommerce.reaction.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.usecase.query.GetCommentReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.result.GetCommentReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.GetPostReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;
import java.util.List;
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
  List<Reaction> findByTarget(ReactionTargetType targetType, String targetId);
  PageResult<ReactionSummaryResult.EmojiCount> getSummaryPage(
      GetReactionSummaryPageQuery query);
  List<GetPostReactionSummaryResult> getTop10PostSummaryList(
      GetPostReactionSummaryListQuery query);
  List<GetCommentReactionSummaryResult> getCommentSummaryPage(
      GetCommentReactionSummaryListQuery query);
}
