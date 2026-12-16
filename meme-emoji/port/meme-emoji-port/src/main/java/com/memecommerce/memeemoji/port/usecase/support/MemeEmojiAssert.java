package com.memecommerce.memeemoji.port.usecase.support;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.contract.usecase.request.FinalMemeEmojiImageDecisionRequest;
import com.memecommerce.memeemoji.contract.usecase.request.image.ImageOneRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.usecase.constants.MemeEmojiImageRequestConstants;
import java.util.List;

public final class MemeEmojiAssert {

  private static final int MAX_IMAGE_COUNT = 10;
  private static final int MAX_FINAL_IMAGE_COUNT = 11;

  private MemeEmojiAssert() {}

  public static void validatePatchRequest(
      String name,
      String description,
      String details,
      List<String> tags,
      String price,
      String saleStartAt,
      String saleEndAt,
      Boolean searchable) {
    if (name == null || description == null || details == null || tags == null || tags.isEmpty()
        || price == null || saleStartAt == null || saleEndAt == null || searchable == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "요청에 변경되는 요소가 없습니다.");
  }

  public static void requireOwnerSubWhenMine(boolean mine, String ownerSub) {
    if (mine) {
      ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    }
  }

  public static void requireRejectReasonWhenRejected(boolean approve, String rejectReason) {
    if (!approve) {
      ValidationAssert.requireNonBlank("rejectReason", rejectReason);
    }
  }

  public static List<MemeEmojiImageRef> requireMemeEmojiImageRefs(
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return requireImageRefs(memeEmojiImageRefs, MAX_IMAGE_COUNT);
  }

  public static List<MemeEmojiImageRef> requireFinalImageRefs(
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return requireImageRefs(memeEmojiImageRefs, MAX_FINAL_IMAGE_COUNT);
  }

  private static List<MemeEmojiImageRef> requireImageRefs(
      List<MemeEmojiImageRef> memeEmojiImageRefs, int maxCount) {
    ValidationAssert.requireNonNull("memeEmojiImageRefs", memeEmojiImageRefs);
    if (memeEmojiImageRefs.isEmpty() || memeEmojiImageRefs.size() > maxCount) {
      throw new IllegalArgumentException("memeEmojiImageRefs must contain 1 to " + maxCount + " items.");
    }
    return List.copyOf(memeEmojiImageRefs);
  }

  public static List<ImageOneRequest> requireImageRequests(
      List<ImageOneRequest> imageRequests) {
    ValidationAssert.requireNonNull("imageRequests", imageRequests);
    requireNotEmptyImageRequests(imageRequests);
    requirePrimaryImageOnlyOne(imageRequests);
    return List.copyOf(imageRequests);
  }

  public static List<ImageOneRequest> requireFinalImageRequests(
      List<ImageOneRequest> imageRequests) {
    ValidationAssert.requireNonNull("imageRequests", imageRequests);
    requireMaxImageCount(imageRequests);
    requireNotEmptyImageRequests(imageRequests);
    requirePrimaryImageOnlyOne(imageRequests);
    return List.copyOf(imageRequests);
  }

  public static List<FinalMemeEmojiImageDecisionRequest> requireFinalImageDecisions(
      List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    ValidationAssert.requireNonNull("imageDecisions", imageDecisions);
    if (imageDecisions.isEmpty() || imageDecisions.size() > MAX_FINAL_IMAGE_COUNT) {
      throw new IllegalArgumentException("imageDecisions must contain 1 to " + MAX_FINAL_IMAGE_COUNT + " items.");
    }
    return List.copyOf(imageDecisions);
  }

  public static List<FinalMemeEmojiImageDecisionRequest> requireRejectedFinalImageDecisions(
      List<FinalMemeEmojiImageDecisionRequest> imageDecisions) {
    List<FinalMemeEmojiImageDecisionRequest> copied = requireFinalImageDecisions(imageDecisions);
    if (copied.stream().noneMatch(decision -> !decision.isApprove())) {
      throw new IllegalArgumentException(
          "rejectFinal request requires at least one rejected image.");
    }
    return copied;
  }

  public static void requireImageFileSize(long size) {
    ValidationAssert.requireTrue(size > 0, "file size must be positive.");
    ValidationAssert.requireTrue(
        size <= MemeEmojiImageRequestConstants.MAX_SIZE,
        "file size must be 10MB or less.");
  }

  public static void requireImageMetadata(
      String mimeType, String fileKey, String originalFilename) {
    ValidationAssert.requireNonBlank("mimeType", mimeType);
    ValidationAssert.requireNonBlank("fileKey", fileKey);
    ValidationAssert.requireNonBlank("originalFilename", originalFilename);

    ValidationAssert.requireTrue(
        mimeType.length() <= MemeEmojiImageRequestConstants.MAX_MIME_TYPE_LENGTH,
        "mimeType length must be 100 or less.");
    ValidationAssert.requireTrue(
        fileKey.length() <= MemeEmojiImageRequestConstants.MAX_FILE_KEY_LENGTH,
        "fileKey length must be 500 or less.");
    ValidationAssert.requireTrue(
        originalFilename.length() <= MemeEmojiImageRequestConstants.MAX_ORIGINAL_FILENAME_LENGTH,
        "originalFilename length must be 255 or less.");
  }

  private static void requireMaxImageCount(List<ImageOneRequest> imageRequests) {
    if (imageRequests.size() > MAX_IMAGE_COUNT) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.IMAGE_MAX_SIZE);
    }
  }

  private static void requireNotEmptyImageRequests(List<ImageOneRequest> imageRequests) {
    if (imageRequests.isEmpty()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_IMAGE_FILE);
    }
  }

  private static void requirePrimaryImageOnlyOne(List<ImageOneRequest> imageRequests) {
    long primaryImageCount = imageRequests.stream()
        .filter(ImageOneRequest::isPrimary)
        .count();
    if (primaryImageCount != 1) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    }
  }
}
