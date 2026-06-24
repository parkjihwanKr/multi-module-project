package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface CreateReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot,
      CreateReactionRequest request,
      boolean reactionAlreadyExists);
}
