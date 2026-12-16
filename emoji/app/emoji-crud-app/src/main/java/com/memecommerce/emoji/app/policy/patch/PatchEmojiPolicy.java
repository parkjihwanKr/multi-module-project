package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;

public interface PatchEmojiPolicy {
  void validate(
      PatchEmojiPackRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before);
}
