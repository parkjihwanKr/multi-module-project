package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.port.usecase.request.CreatePostReactionRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public interface CreatePostReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot, PostSnapshot postSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreatePostReactionRequest request);
}
