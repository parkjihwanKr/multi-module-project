package com.memecommerce.reaction.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.usecase.query.GetCommentReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.result.GetCommentReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.GetPostReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionQueryServiceImplV1 implements ReactionQueryServiceV1 {

  private final ReactionQueryRepositoryV1 queryRepository;

  @Override
  public Optional<Reaction> findByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    return queryRepository.findByTargetUserEmoji(
        targetType, targetId, userSub, emojiType, reactionEmojiId);
  }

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

  @Override
  public Reaction getById(String id) {
    return queryRepository.findById(id).orElseThrow(
        ()-> new ReactionCustomException(ReactionExceptionCode.NOT_FOUND));
  }

  @Override
  public List<Reaction> findByTarget(ReactionTargetType targetType, String targetId) {
    return queryRepository.findByTarget(targetType, targetId);
  }

  @Override
  public PageResult<ReactionSummaryResult.EmojiCount> getSummaryPage(
      GetReactionSummaryPageQuery query) {
    return queryRepository.getSummaryPage(query);
  }

  @Override
  public List<GetPostReactionSummaryResult> getTop10PostSummaryList(
      GetPostReactionSummaryListQuery query){
    return queryRepository.getTop10PostSummaryList(query);
  }
  @Override
  public List<GetCommentReactionSummaryResult> getCommentSummaryPage(
      GetCommentReactionSummaryListQuery query) {
    return null;
  }
}
