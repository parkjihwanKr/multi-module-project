package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.util.List;
import java.util.Locale;

public class PatchEmojiImagePolicyImplV1 implements PatchEmojiImagePolicy {
  private static final String ILLUSTRATOR = "ILLUSTRATOR";
  private static final String ROLE_PREFIX = "ROLE_";

  @Override
  public void validate(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before) {
    validateRequired(request, userFileIdentitySnapshot, before);

    if (before.getIsDeleted())
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);

    validateEmojiPack(request, before);
    validateRequester(request, userFileIdentitySnapshot, before);

    EmojiImageRef targetImageRef = findTargetImageRef(request, before);
    validatePrimaryImage(request, before.getEmojiImageRefs(), targetImageRef);
  }

  @Override
  public void validateCreatedFileSnapshots(List<FileSnapshot> fileSnapshots) {
    if (fileSnapshots == null || fileSnapshots.size() != 1 || fileSnapshots.get(0) == null) {
      throw new EmojiCustomException(
          EmojiExceptionCode.EXTERNAL_FILE_ERROR,
          "created file snapshot must match requested emoji image");
    }
  }

  private void validateRequired(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before) {
    if (request == null
        || userFileIdentitySnapshot == null
        || before == null
        || before.getEmojiImageRefs() == null) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT);
    }
  }

  private void validateEmojiPack(PatchEmojiImageFileRequest request, EmojiPack before) {
    if (!request.getEmojiId().equals(before.getId())) {
      throw new EmojiCustomException(EmojiExceptionCode.NOT_FOUND);
    }
  }

  private void validateRequester(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before) {
    if (!ILLUSTRATOR.equals(normalizeRole(request.getRole()))
        || !request.getSub().equals(userFileIdentitySnapshot.getSub())
        || !request.getSub().equals(before.getOwnerSub())) {
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
    }
  }

  private EmojiImageRef findTargetImageRef(
      PatchEmojiImageFileRequest request, EmojiPack before) {
    return before.getEmojiImageRefs().stream()
        .filter(imageRef -> request.getImageId().equals(imageRef.getId()))
        .findFirst()
        .orElseThrow(
            () -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
  }

  private void validatePrimaryImage(
      PatchEmojiImageFileRequest request,
      List<EmojiImageRef> imageRefs,
      EmojiImageRef targetImageRef) {
    long finalPrimaryCount =
        imageRefs.stream()
            .filter(imageRef -> isPrimaryAfterPatch(request, targetImageRef, imageRef))
            .count();

    if (finalPrimaryCount != 1) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }

  private boolean isPrimaryAfterPatch(
      PatchEmojiImageFileRequest request,
      EmojiImageRef targetImageRef,
      EmojiImageRef imageRef) {
    if (targetImageRef.getId().equals(imageRef.getId()))
      return Boolean.TRUE.equals(request.getIsPrimary());

    if (Boolean.TRUE.equals(request.getIsPrimary())) return false;

    return Boolean.TRUE.equals(imageRef.isPrimary());
  }

  // 여기 NORM 해야함.
  private String normalizeRole(String authority) {
    String normalizedAuthority = authority.toUpperCase(Locale.ROOT);
    if (!normalizedAuthority.startsWith(ROLE_PREFIX)) {
      return normalizedAuthority;
    }
    return normalizedAuthority.substring(ROLE_PREFIX.length());
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
