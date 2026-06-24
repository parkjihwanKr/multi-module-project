package com.memecommerce.reaction.app.policy.patch;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.Objects;

public class PatchReactionPolicyImplV1 implements PatchReactionPolicy{

  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Reaction reaction,
      PatchReactionRequest request,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot, MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot){
    if (userIdentitySnapshot == null
        || reaction == null
        || request == null
        || request.getEmojiType() == null
        || isBlank(request.getReactionEmojiId())
        || request.getTargetType() == null
        || isBlank(request.getTargetId())
        || isBlank(request.getId())
        || isBlank(request.getSub())) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    if (!Objects.equals(userIdentitySnapshot.getSub(), request.getSub())) {
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_REQUESTER_MISMATCH);
    }

    if (!Objects.equals(reaction.getId(), request.getId())) {
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_REACTION_MISMATCH);
    }

    if (!Objects.equals(reaction.getUserSub(), userIdentitySnapshot.getSub())) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_MATCH_SUB);
    }

    validatePostAvailable(postSnapshot);

    if (reaction.getTargetType() != request.getTargetType()
        || !Objects.equals(reaction.getTargetId(), request.getTargetId())) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    if (request.getTargetType() == ReactionTargetType.POST) {
      if (postSnapshot == null
          || !Objects.equals(postSnapshot.getId(), request.getTargetId())
          || commentSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_POST_MISMATCH);
      }
    } else if (request.getTargetType() == ReactionTargetType.COMMENT) {
      if (commentSnapshot == null
          || !Objects.equals(commentSnapshot.getId(), request.getTargetId())) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_COMMENT_MISMATCH);
      }
    } else {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    if (request.getEmojiType() == ReactionEmojiType.MEME_EMOJI) {
      if (memeEmojiPackSnapshot == null
          || !Objects.equals(memeEmojiPackSnapshot.getId(), request.getReactionEmojiId())
          || emojiImageSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
      }
      return;
    }

    if (request.getEmojiType() == ReactionEmojiType.EMOJI) {
      if (emojiImageSnapshot == null
          || !Objects.equals(emojiImageSnapshot.getId(), request.getReactionEmojiId())
          || !emojiImageSnapshot.isAvailableForReaction()
          || memeEmojiPackSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
      }
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new ReactionCustomException(ReactionExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
