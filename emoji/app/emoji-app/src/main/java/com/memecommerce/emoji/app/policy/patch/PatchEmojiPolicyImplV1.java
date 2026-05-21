package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class PatchEmojiPolicyImplV1 implements PatchEmojiPolicy{

  @Override
  public void validate(
      PatchEmojiRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before) {
    if (before.getIsDeleted()) {
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    }

    if (!before.getOwnerSub().equals(userFileIdentitySnapshot.getSub())
        || !request.getSub().equals(userFileIdentitySnapshot.getSub())) {
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
    }

    if (request.getName() == null && request.getDescription() == null
        && !request.hasImageChanges()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "name, description, or images is required");
    }

    if (!request.hasImageChanges()) return;

    boolean hasId = request.getEmojiImageRequests().stream()
        .anyMatch(image -> image.getId() != null && !image.getId().isBlank());
    boolean hasNoId = request.getEmojiImageRequests().stream()
        .anyMatch(image -> image.getId() == null || image.getId().isBlank());
    if (hasId && hasNoId) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "images must use either all ids for partial patch or no ids for full replacement");
    }

    if (!hasId) {
      validateFullReplacementPrimary(request);
      return;
    }

    Set<String> existingImageIds = before.getEmojiImageRefs().stream()
        .map(imageRef -> imageRef.getId())
        .collect(Collectors.toSet());
    Set<String> patchImageIds = request.getEmojiImageRequests().stream()
        .map(PatchEmojiImageRequest::getId)
        .collect(Collectors.toSet());

    if (patchImageIds.size() != request.getEmojiImageRequests().size()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "images must not contain duplicate ids");
    }

    if (!existingImageIds.containsAll(patchImageIds)) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "images contain unknown emoji image id");
    }

    validatePartialPatchPrimary(request, before);
  }

  private void validateFullReplacementPrimary(PatchEmojiRequest request) {
    long primaryCount = request.getEmojiImageRequests().stream()
        .filter(image -> Boolean.TRUE.equals(image.getIsPrimary()))
        .count();
    if (primaryCount != 1L) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }

  private void validatePartialPatchPrimary(PatchEmojiRequest request, EmojiPack before) {
    Map<String, PatchEmojiImageRequest> patchImageById = request.getEmojiImageRequests().stream()
        .collect(Collectors.toMap(PatchEmojiImageRequest::getId, image -> image));
    boolean hasNewPrimary = request.getEmojiImageRequests().stream()
        .anyMatch(image -> Boolean.TRUE.equals(image.getIsPrimary()));

    long primaryCount = before.getEmojiImageRefs().stream()
        .filter(imageRef -> {
          PatchEmojiImageRequest patchImage = patchImageById.get(imageRef.getId());
          if (patchImage != null) return Boolean.TRUE.equals(patchImage.getIsPrimary());
          if (hasNewPrimary) return false;
          return Boolean.TRUE.equals(imageRef.isPrimary());
        })
        .count();

    if (primaryCount != 1L) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }
}
