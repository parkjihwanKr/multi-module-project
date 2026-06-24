package com.memecommerce.reaction.app.policy.patch;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface PatchReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Reaction reaction,
      PatchReactionRequest request,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot, MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot);
}
