package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(toBuilder = true)
public class GetPromotionResponse {
  private final TimeSaleResponse timeSale;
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
  private final ImageResponse imageRef;
  private final ImageResponse mobileImageRef;

  public GetPromotionResponse withMobileImageRef(ImageResponse mobileImage) {
    return toBuilder().mobileImageRef(mobileImage).build();
  }

  public GetPromotionResponse withTimeSaleDetails(
      com.memecommerce.promotion.domain.entity.TimeSaleDetails details) {
    return builder()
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
        .imageRef(imageRef)
        .mobileImageRef(mobileImageRef)
        .timeSale(
            details.getStockAllocations().isEmpty()
                ? null
                : new TimeSaleResponse(
                    details.getUnitPrice(),
                    details.getStockAllocations().stream()
                        .map(
                            x ->
                                new StockAllocationResponse(
                                    x.getColor(), x.getSize(), x.getQuantity()))
                        .toList()))
        .build();
  }

  public record TimeSaleResponse(
      String unitPrice, java.util.List<StockAllocationResponse> stockAllocations) {}

  public record StockAllocationResponse(String color, String size, long quantity) {}

  public static GetPromotionResponse of(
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
      String deletedAt,
      ImageResponse imageRef) {
    return GetPromotionResponse.builder()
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
        .imageRef(imageRef)
        .build();
  }

  /** 최종 이미지가 아직 제출되지 않은 프로모션에서는 null로 응답한다. */
  @Getter
  @Builder
  public static class ImageResponse {
    private final String fileId;
    private final String bucket;
    private final String fileKey;
    private final String contentType;
    private final Long size;
    private final boolean primary;
    private final String status;
    private final String rejectReason;
    private final String createdAt;
    private final String updatedAt;

    public static ImageResponse of(
        String fileId,
        String bucket,
        String fileKey,
        String contentType,
        Long size,
        boolean primary,
        String status,
        String rejectReason,
        String createdAt,
        String updatedAt) {
      return ImageResponse.builder()
          .fileId(fileId)
          .bucket(bucket)
          .fileKey(fileKey)
          .contentType(contentType)
          .size(size)
          .primary(primary)
          .status(status)
          .rejectReason(rejectReason)
          .createdAt(createdAt)
          .updatedAt(updatedAt)
          .build();
    }
  }
}
