package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;

public interface PatchEmojiPolicy {
  void validate(
      PatchEmojiRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before);
}
