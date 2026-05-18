package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.CreateCommentReactionRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public class CreateCommentReactionPolicyImplV1 implements CreateCommentReactionPolicy{
  
  public void validate(
      UserIdentitySnapshot userIdentitySnapshot, CommentSnapshot commentSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreateCommentReactionRequest request) {
    if (userIdentitySnapshot == null || commentSnapshot == null || request == null)
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_CONTEXT_REQUIRED);

    if (!request.getSub().equals(userIdentitySnapshot.getSub()))
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_REQUESTER_MISMATCH);

    if (!request.getCommentId().equals(commentSnapshot.getId()))
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_COMMENT_MISMATCH);

    validateEmojiContext(memeEmojiSnapshot, emojiSnapshot, request);
  }

  private void validateEmojiContext(
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreateCommentReactionRequest request) {
    if (request.getMemeEmojiId() != null) {
      if (memeEmojiSnapshot == null
          || !request.getMemeEmojiId().equals(memeEmojiSnapshot.getId())
          || emojiSnapshot != null) {
        throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
      }
      return;
    }

    if (emojiSnapshot == null
        || !request.getEmojiId().equals(emojiSnapshot.getId())
        || memeEmojiSnapshot != null) {
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_EMOJI_CONTEXT_MISMATCH);
    }
  }
}
