package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.export.policy.PostAccessPolicy;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class CreateReactionPolicyImplV1 implements CreateReactionPolicy {

  @Override
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot,
      CreateReactionRequest request,
      boolean reactionAlreadyExists) {
    if (userIdentitySnapshot == null || request == null)
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_CONTEXT_REQUIRED);

    if (!request.getSub().equals(userIdentitySnapshot.getSub()))
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_REQUESTER_MISMATCH);

    if (request.getTargetType() != ReactionTargetType.CATALOG_COMMENT) {
      validatePostAvailable(postSnapshot);
    }
    validateTargetContext(postSnapshot, commentSnapshot, request, userIdentitySnapshot);
    validateEmojiContext(memeEmojiPackSnapshot, emojiImageSnapshot, request);
    validateDuplicate(reactionAlreadyExists);
  }

  private void validatePostAvailable(PostSnapshot postSnapshot) {
    if (postSnapshot == null || postSnapshot.isDeleted()) {
      throw new ReactionCustomException(ReactionExceptionCode.POST_DELETED_REQUEST_FORBIDDEN);
    }
  }

  private void validateTargetContext(
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      CreateReactionRequest request,
      UserIdentitySnapshot userIdentitySnapshot) {
    if (request.getTargetType() == ReactionTargetType.POST) {
      if (postSnapshot == null || !request.getTargetId().equals(postSnapshot.getId())) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_POST_MISMATCH);
      }
      validatePostAccess(postSnapshot.getAccessLevel(), userIdentitySnapshot.getRole());
      return;
    }

    if (request.getTargetType() == ReactionTargetType.CATALOG_COMMENT
        && (commentSnapshot == null || !commentSnapshot.isVisibleCatalogComment())) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
    }

    if (request.getTargetType() == ReactionTargetType.COMMENT
        || request.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      if (commentSnapshot == null || !request.getTargetId().equals(commentSnapshot.getId())) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_COMMENT_MISMATCH);
      }
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void validateEmojiContext(
      MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot,
      CreateReactionRequest request) {
    if (request.getEmojiType() == ReactionEmojiType.MEME_EMOJI) {
      if (memeEmojiPackSnapshot == null
          || !request.getReactionEmojiId().equals(memeEmojiPackSnapshot.getId())
          || emojiImageSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
      }
      return;
    }

    if (request.getEmojiType() == ReactionEmojiType.EMOJI) {
      if (emojiImageSnapshot == null
          || !request.getReactionEmojiId().equals(emojiImageSnapshot.getId())
          || !(request.getTargetType() == ReactionTargetType.CATALOG_COMMENT
              ? emojiImageSnapshot.isAvailableForOwnedReaction() : emojiImageSnapshot.isAvailableForReaction())
          || memeEmojiPackSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
      }
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void validatePostAccess(String accessLevel, String role) {
    PostAccessPolicy.validateAccess(accessLevel, role, this::toReactionException);
  }

  private void validateDuplicate(boolean reactionAlreadyExists) {
    if (reactionAlreadyExists) {
      throw new ReactionCustomException(ReactionExceptionCode.ALREADY_EXISTS);
    }
  }

  private ReactionCustomException toReactionException(PostAccessPolicy.Failure failure) {
    return switch (failure) {
      case NOT_EXIST_ACCESS_LEVEL ->
          new ReactionCustomException(ReactionExceptionCode.NOT_EXIST_ACCESS_LEVEL);
      case SELLER_POST_USER_FORBIDDEN, ADMIN_POST_NON_ADMIN_FORBIDDEN ->
          new ReactionCustomException(ReactionExceptionCode.CREATE_POST_ACCESS_FORBIDDEN);
    };
  }
}
