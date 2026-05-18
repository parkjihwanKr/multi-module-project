package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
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
      EmojiSnapshot emojiSnapshot,
      CreateReactionRequest request);
}
