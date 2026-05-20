package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;

public interface PatchEmojiImagePolicy {
  void validate(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before);
}
