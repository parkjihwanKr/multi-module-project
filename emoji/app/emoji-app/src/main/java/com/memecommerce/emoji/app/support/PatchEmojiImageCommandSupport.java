package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PatchEmojiImageCommandSupport {
  private PatchEmojiImageCommandSupport() {}

  public static EmojiImageRef findTargetImageRef(EmojiPack emojiPack, String imageId) {
    return emojiPack.getEmojiImageRefs().stream()
        .filter(imageRef -> imageId.equals(imageRef.getId()))
        .findFirst()
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
  }

  public static PatchEmojiImageCommand toPatchEmojiImageCommand(EmojiImageRef imageRef) {
    return PatchEmojiImageCommand.of(
        imageRef.getId(),
        imageRef.getFileId(),
        imageRef.getFileKey(),
        imageRef.getOriginalFilename(),
        imageRef.getMimeType(),
        imageRef.getSize(),
        imageRef.isPrimary(),
        imageRef.getStatus(),
        imageRef.getRejectReason());
  }

  public static List<PatchEmojiImageCommand> toReplacePrimaryImageCommands(
      EmojiPack before,
      String primaryImageId) {
    List<PatchEmojiImageCommand> commands = before.getEmojiImageRefs().stream()
        .map(imageRef -> {
          PatchEmojiImageCommand existing = toPatchEmojiImageCommand(imageRef);
          return PatchEmojiImageCommand.of(
              existing.getId(),
              existing.getFileId(),
              existing.getFileKey(),
              existing.getOriginalFilename(),
              existing.getContentType(),
              existing.getSize(),
              primaryImageId.equals(existing.getId()));
        })
        .toList();
    validatePrimaryImage(commands);
    return commands;
  }

  public static List<PatchEmojiImageCommand> toPatchEmojiImageCommandsForPatchImage(
      EmojiPack before,
      PatchEmojiImageFileRequest request,
      FileSnapshot newFileSnapshot,
      EmojiImageRef targetImageRef) {
    return before.getEmojiImageRefs().stream()
        .map(imageRef -> {
          if (targetImageRef.getId().equals(imageRef.getId())) {
            return PatchEmojiImageCommand.of(
                imageRef.getId(),
                newFileSnapshot.getId(),
                newFileSnapshot.getKey(),
                request.getOriginalFilename(),
                newFileSnapshot.getContentType(),
                newFileSnapshot.getSize(),
                request.getIsPrimary());
          }

          PatchEmojiImageCommand existing = toPatchEmojiImageCommand(imageRef);
          if (!Boolean.TRUE.equals(request.getIsPrimary())) return existing;

          return PatchEmojiImageCommand.of(
              existing.getId(),
              existing.getFileId(),
              existing.getFileKey(),
              existing.getOriginalFilename(),
              existing.getContentType(),
              existing.getSize(),
              false);
        })
        .toList();
  }

  public static List<PatchEmojiImageCommand> mergePartialPatchImages(
      EmojiPack before,
      List<PatchEmojiImageRequest> imageRequests,
      List<FileSnapshot> fileSnapshots) {
    Map<String, PatchEmojiImageCommand> replacementById = new HashMap<>();
    boolean hasNewPrimary = imageRequests.stream()
        .anyMatch(imageRequest -> Boolean.TRUE.equals(imageRequest.getIsPrimary()));

    for (int i = 0; i < imageRequests.size(); i++) {
      PatchEmojiImageRequest imageRequest = imageRequests.get(i);
      FileSnapshot fileSnapshot = fileSnapshots.get(i);
      replacementById.put(
          imageRequest.getId(),
          PatchEmojiImageCommand.of(
              fileSnapshot.getId(),
              fileSnapshot.getId(),
              fileSnapshot.getKey(),
              imageRequest.getOriginalFilename(),
              fileSnapshot.getContentType(),
              fileSnapshot.getSize(),
              imageRequest.getIsPrimary()));
    }

    return before.getEmojiImageRefs().stream()
        .map(imageRef -> {
          PatchEmojiImageCommand replacement = replacementById.get(imageRef.getId());
          if (replacement != null) return replacement;

          PatchEmojiImageCommand existing = toPatchEmojiImageCommand(imageRef);
          if (!hasNewPrimary) return existing;

          return PatchEmojiImageCommand.of(
              existing.getId(),
              existing.getFileId(),
              existing.getFileKey(),
              existing.getOriginalFilename(),
              existing.getContentType(),
              existing.getSize(),
              false);
        })
        .toList();
  }

  public static List<PatchEmojiImageCommand> toPatchEmojiImageCommands(
      List<FileSnapshot> fileSnapshotList,
      List<PatchEmojiImageRequest> requestEmojiImageList) {
    if (fileSnapshotList == null || fileSnapshotList.size() != requestEmojiImageList.size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.EXTERNAL_FILE_ERROR,
          "patched file snapshots must match requested emoji images");
    }

    List<PatchEmojiImageCommand> commands = new ArrayList<>();
    for (int i = 0; i < fileSnapshotList.size(); i++) {
      FileSnapshot fileSnapshot = fileSnapshotList.get(i);
      PatchEmojiImageRequest imageRequest = requestEmojiImageList.get(i);

      commands.add(PatchEmojiImageCommand.of(
          null,
          fileSnapshot.getId(),
          fileSnapshot.getKey(),
          imageRequest.getOriginalFilename(),
          fileSnapshot.getContentType(),
          fileSnapshot.getSize(),
          imageRequest.getIsPrimary()));
    }
    return commands;
  }

  public static void validatePrimaryImage(List<PatchEmojiImageCommand> commands) {
    long primaryCount = commands.stream()
        .filter(command -> Boolean.TRUE.equals(command.getIsPrimary()))
        .count();
    if (primaryCount != 1L) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }
}
