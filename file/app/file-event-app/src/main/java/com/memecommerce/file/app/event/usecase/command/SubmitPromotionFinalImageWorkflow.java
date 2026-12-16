package com.memecommerce.file.app.event.usecase.command;

import com.memecommerce.file.domain.exception.FileCustomException;

/** Presigned upload 완료 후 프로모션 최종안 제출에 필요한 정규화된 워크플로우 입력이다. */
@lombok.Getter
@lombok.EqualsAndHashCode
public final class SubmitPromotionFinalImageWorkflow {
  private final String promotionId;
  private final String userSub;
  private final String pubId;
  private final String nickname;
  private final PromotionImage image;
  private final PromotionImage mobileImage;

  public SubmitPromotionFinalImageWorkflow(String promotionId, String userSub, String pubId,
      String nickname, PromotionImage image) {
    this(promotionId, userSub, pubId, nickname, image, null);
  }

  @lombok.Builder
  public SubmitPromotionFinalImageWorkflow(
      String promotionId, String userSub, String pubId, String nickname, PromotionImage image, PromotionImage mobileImage) {
    if (image == null) throw FileCustomException.invalidArgument("image must not be null");
    this.promotionId = requireText("promotionId", promotionId);
    this.userSub = requireText("userSub", userSub);
    this.pubId = requireText("pubId", pubId);
    this.nickname = requireText("nickname", nickname);
    this.image = image;
    this.mobileImage = mobileImage;
  }

  public static SubmitPromotionFinalImageWorkflow of(
      String promotionId, String userSub, String pubId, String nickname, PromotionImage image) {
    return SubmitPromotionFinalImageWorkflow.builder()
        .promotionId(promotionId)
        .userSub(userSub)
        .pubId(pubId)
        .nickname(nickname)
        .image(image)
        .build();
  }

  @lombok.Getter
  @lombok.EqualsAndHashCode
  public static final class PromotionImage {
    private final String key;
    private final String contentType;
    private final long size;

    public PromotionImage(String key, String contentType, long size) {
      if (size < 0)
        throw FileCustomException.invalidArgument("promotionImage.size must not be negative");
      this.key = requireText("promotionImage.key", key);
      this.contentType = requireText("promotionImage.contentType", contentType);
      this.size = size;
    }

    public String key() {
      return key;
    }

    public String contentType() {
      return contentType;
    }

    public long size() {
      return size;
    }
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw FileCustomException.invalidArgument(fieldName + " must not be blank");
    return value;
  }

  public String promotionId() {
    return promotionId;
  }

  public String userSub() {
    return userSub;
  }

  public String pubId() {
    return pubId;
  }

  public String nickname() {
    return nickname;
  }

  public PromotionImage mobileImage() {
    return mobileImage;
  }

  public PromotionImage image() {
    return image;
  }
}
