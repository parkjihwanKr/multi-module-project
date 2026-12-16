package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionResponse {
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String targetName;
  private final String userSub;
  private final String type;
  private final String status;
  private final String title;
  private final String description;
  private final String promotionFee;
  private final String startAt;
  private final String endAt;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private RegisterPromotionResponse(
      String id, String targetType, String targetId, String targetName,
      String userSub, String type, String status, String title, String description,
      String promotionFee, String startAt, String endAt, String createdAt, String updatedAt) {
    this.id = id;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetName = targetName;
    this.userSub = userSub;
    this.type = type;
    this.status = status;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static RegisterPromotionResponse of(
      String id, String targetType, String targetId, String targetName,
      String userSub, String type, String status, String title, String description,
      String promotionFee, String startAt, String endAt, String createdAt, String updatedAt) {
    return RegisterPromotionResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .userSub(userSub)
        .type(type)
        .status(status)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }
}
