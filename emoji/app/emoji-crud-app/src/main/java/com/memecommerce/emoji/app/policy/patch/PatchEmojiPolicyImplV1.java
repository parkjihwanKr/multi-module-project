package com.memecommerce.emoji.app.policy.patch;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class PatchEmojiPolicyImplV1 implements PatchEmojiPolicy{

  @Override
  public void validate(
      PatchEmojiPackRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before) {
    if (before.getIsDeleted()) {
      throw new EmojiCustomException(EmojiExceptionCode.ALREADY_DELETED_ITEM);
    }

    if (before.getStatus() != EmojiPackStatus.REVIEW_PENDING) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "승인 대기 상태의 이모지 팩만 수정할 수 있습니다.");
    }

    if (!before.getOwnerSub().equals(userFileIdentitySnapshot.getSub())
        || !request.getSub().equals(userFileIdentitySnapshot.getSub())) {
      throw new EmojiCustomException(EmojiExceptionCode.UNAUTHORIZED);
    }

    if (!request.hasPatchValue()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "수정할 값이 하나 이상 필요합니다.");
    }

    validateMergedSalePeriod(request, before);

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

  private void validateMergedSalePeriod(PatchEmojiPackRequest request, EmojiPack before) {
    Instant saleStartAt =
        request.hasSaleStartAtChange() ? request.getSaleStartAt() : before.getSaleStartAt();
    Instant saleEndAt =
        request.hasSaleEndAtChange() ? request.getSaleEndAt() : before.getSaleEndAt();

    if (saleStartAt != null && saleEndAt != null && !saleEndAt.isAfter(saleStartAt)) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_ARGUMENT,
          "saleEndAt은 saleStartAt보다 이후여야 합니다.");
    }
  }

  private void validateFullReplacementPrimary(PatchEmojiPackRequest request) {
    long primaryCount = request.getEmojiImageRequests().stream()
        .filter(image -> Boolean.TRUE.equals(image.getIsPrimary()))
        .count();
    if (primaryCount != 1L) {
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }

  private void validatePartialPatchPrimary(PatchEmojiPackRequest request, EmojiPack before) {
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
