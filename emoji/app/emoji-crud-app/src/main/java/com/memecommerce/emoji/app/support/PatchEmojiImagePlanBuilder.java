package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.util.List;

public final class PatchEmojiImagePlanBuilder {
  private PatchEmojiImagePlanBuilder() {}

  public static PatchEmojiImagePlan build(
      FileOutboundPortV1 fileOutboundPort,
      EmojiPack before,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      List<PatchEmojiImageRequest> imageRequests) {
    if (imageRequests == null || imageRequests.isEmpty()) {
      List<PatchEmojiImageCommand> commands = before.getEmojiImageRefs().stream()
          .map(PatchEmojiImageCommandSupport::toPatchEmojiImageCommand)
          .toList();
      PatchEmojiImageCommandSupport.validatePrimaryImage(commands);
      return PatchEmojiImagePlan.from(commands, List.of(), List.of());
    }

    List<FileSnapshot> fileSnapshots = fileOutboundPort.createEmojiImageFiles(
        EmojiFileCommandSupport.toCreateEmojiFileCommandForPatch(
            userFileIdentitySnapshot, imageRequests));
    if (fileSnapshots == null || fileSnapshots.size() != imageRequests.size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.EXTERNAL_FILE_ERROR,
          "created file snapshots must match requested emoji images");
    }

    boolean partialPatch = imageRequests.stream()
        .allMatch(imageRequest -> imageRequest.getId() != null && !imageRequest.getId().isBlank());
    List<PatchEmojiImageCommand> commands = partialPatch
        ? PatchEmojiImageCommandSupport.mergePartialPatchImages(before, imageRequests, fileSnapshots)
        : PatchEmojiImageCommandSupport.toPatchEmojiImageCommands(fileSnapshots, imageRequests);
    PatchEmojiImageCommandSupport.validatePrimaryImage(commands);

    List<String> newFileKeys = fileSnapshots.stream()
        .map(FileSnapshot::getKey)
        .toList();
    List<String> oldFileKeys = partialPatch
        ? before.getEmojiImageRefs().stream()
            .filter(imageRef -> imageRequests.stream()
                .anyMatch(request -> request.getId().equals(imageRef.getId())))
            .map(EmojiImageRef::getFileKey)
            .toList()
        : before.getEmojiImageRefs().stream()
            .map(EmojiImageRef::getFileKey)
            .toList();

    return PatchEmojiImagePlan.from(commands, newFileKeys, oldFileKeys);
  }
}
