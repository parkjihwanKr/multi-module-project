package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.util.ArrayList;
import java.util.List;

public final class EmojiFileCommandSupport {
  private EmojiFileCommandSupport() {}

  public static CreateEmojiFileCommand toCreateEmojiFileCommandForPatch(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      List<PatchEmojiImageRequest> requestEmojiImageList) {
    List<CreateEmojiFileItemCommand> fileItemCommands = new ArrayList<>();
    for (PatchEmojiImageRequest emojiImageRequest : requestEmojiImageList) {
      fileItemCommands.add(CreateEmojiFileItemCommand.of(
          emojiImageRequest.getSize(),
          emojiImageRequest.getMimeType(),
          emojiImageRequest.getFileKey(),
          emojiImageRequest.getOriginalFilename()));
    }

    return CreateEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        fileItemCommands);
  }

  public static CreateEmojiFileCommand toCreateEmojiFileCommandForPatchImage(
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      PatchEmojiImageFileRequest request) {
    return CreateEmojiFileCommand.of(
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getPubId(),
        userFileIdentitySnapshot.getNickname(),
        List.of(
            CreateEmojiFileItemCommand.of(
                request.getSize(),
                request.getMimeType(),
                request.getFileKey(),
                request.getOriginalFilename())));
  }
}
