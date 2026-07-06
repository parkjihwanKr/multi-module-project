package com.memecommerce.reaction.app.policy.create;

import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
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
