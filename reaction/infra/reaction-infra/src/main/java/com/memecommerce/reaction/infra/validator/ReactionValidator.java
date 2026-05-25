package com.memecommerce.reaction.infra.validator;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.query.GetCommentReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;

public class ReactionValidator {

  public void validate(Reaction reaction){
    if (reaction == null
        || isBlank(reaction.getId())
        || isBlank(reaction.getTargetId())
        || reaction.getTargetType() == null
        || isBlank(reaction.getTargetKey())
        || isBlank(reaction.getReactionKey())
        || isBlank(reaction.getUserSub())
        || reaction.getEmojiType() == null
        || isBlank(reaction.getReactionEmojiId())
        || reaction.getCreatedAt() == null
        || reaction.getUpdatedAt() == null) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }

  public void existsByTargetUserEmoji(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    if (targetType == null
        || isBlank(targetId)
        || isBlank(userSub)
        || emojiType == null
        || isBlank(reactionEmojiId)) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }

  public void validateId(String id) {
    if (isBlank(id)) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }

  public void validateTarget(ReactionTargetType targetType, String targetId) {
    if (targetType == null || isBlank(targetId)) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }

  public void validateGetSummaryPage(GetReactionSummaryPageQuery query) {
    if (query == null
        || query.getTargetType() == null
        || isBlank(query.getTargetId())
        || query.getEmojiType() == null
        || query.getSort() == null
        || query.getPageRequest() == null) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }

  public void validateGetPostSummaryPage(GetPostReactionSummaryListQuery query) {

  }

  public void validateGetCommentSummaryPage(GetCommentReactionSummaryListQuery query) {

  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
