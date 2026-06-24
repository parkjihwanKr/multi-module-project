package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface ApproveEmojiPolicy {
  void validate(
      ApproveEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack before);
}
