package com.memecommerce.promotion.port.export.usecase.command;

import java.util.Objects;

/** FINALS_PENDING 단계의 프로모션에 최종 이미지를 연결한다. */
public record SubmitPromotionFinalImageCommand(
    String promotionId,
    PromotionImageCommand image,
    PromotionImageCommand mobileImage,
    String expectedStatus,
    String nextStatus) {
  public SubmitPromotionFinalImageCommand(String promotionId, PromotionImageCommand image,
      String expectedStatus, String nextStatus) {
    this(promotionId, image, null, expectedStatus, nextStatus);
  }

  public static SubmitPromotionFinalImageCommand forFinalsPending(
      String promotionId, PromotionImageCommand image, PromotionImageCommand mobileImage) {
    Objects.requireNonNull(mobileImage, "mobileImage");
    if (image.key().equals(mobileImage.key())) {
      throw new IllegalArgumentException("Desktop and mobile images must be different files");
    }
    return new SubmitPromotionFinalImageCommand(
        promotionId, image, mobileImage, FINALS_PENDING, FINALS_REQUESTER_PENDING);
  }

  public static final String FINALS_PENDING = "FINALS_PENDING";
  public static final String FINALS_REQUESTER_PENDING = "FINALS_REQUESTER_PENDING";

  public SubmitPromotionFinalImageCommand {
    if (promotionId == null || promotionId.isBlank()) {
      throw new IllegalArgumentException("promotionId is required");
    }
    Objects.requireNonNull(image, "image");
    if (!FINALS_PENDING.equals(expectedStatus) || !FINALS_REQUESTER_PENDING.equals(nextStatus)) {
      throw new IllegalArgumentException(
          "최종 이미지 제출은 FINALS_PENDING에서 FINALS_REQUESTER_PENDING으로만 전이할 수 있습니다.");
    }
  }

  public static SubmitPromotionFinalImageCommand forFinalsPending(
      String promotionId, PromotionImageCommand image) {
    return new SubmitPromotionFinalImageCommand(
        promotionId, image, FINALS_PENDING, FINALS_REQUESTER_PENDING);
  }
}
