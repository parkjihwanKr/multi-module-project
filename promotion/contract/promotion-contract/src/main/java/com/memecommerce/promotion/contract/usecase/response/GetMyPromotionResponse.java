package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetMyPromotionResponse {
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String targetName;
  private final String userSub;
  private final String type;
  private final String status;
  private final String previousStatus;
  private final String cancelReason;
  private final String rejectReason;
  private final String rejectReasonDetail;
  private final String title;
  private final String description;
  private final String promotionFee;
  private final String startAt;
  private final String endAt;
  private final String createdAt;
  private final String updatedAt;
  private final String deletedAt;

  public static GetMyPromotionResponse of(
      String id,
      String targetType,
      String targetId,
      String targetName,
      String userSub,
      String type,
      String status,
      String previousStatus,
      String cancelReason,
      String rejectReason,
      String rejectReasonDetail,
      String title,
      String description,
      String promotionFee,
      String startAt,
      String endAt,
      String createdAt,
      String updatedAt,
      String deletedAt) {
    return GetMyPromotionResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .userSub(userSub)
        .type(type)
        .status(status)
        .previousStatus(previousStatus)
        .cancelReason(cancelReason)
        .rejectReason(rejectReason)
        .rejectReasonDetail(rejectReasonDetail)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .deletedAt(deletedAt)
        .build();
  }
}
