package com.memecommerce.emoji.app.policy.softdelete;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface SoftDeleteEmojiPolicy {
  void validate(
      SoftDeleteEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack before);
}
