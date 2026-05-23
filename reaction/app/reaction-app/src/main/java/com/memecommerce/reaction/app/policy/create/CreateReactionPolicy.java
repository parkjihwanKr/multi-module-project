package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public interface CreateReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot,
      CreateReactionRequest request,
      boolean reactionAlreadyExists);
}
