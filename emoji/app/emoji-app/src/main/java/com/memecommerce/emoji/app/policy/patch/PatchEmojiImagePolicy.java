package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.util.List;

public interface PatchEmojiImagePolicy {
  void validate(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before);

  void validateCreatedFileSnapshots(List<FileSnapshot> fileSnapshots);
}
