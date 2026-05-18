package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.reaction.port.usecase.request.CreateCommentReactionRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public interface CreateCommentReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot, CommentSnapshot commentSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreateCommentReactionRequest request);
}
