package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.domain.DomainAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchHotDealProductRequest {
  private final String userSub;
  private final String productId;
  private final Instant hotDealStartAt;
  private final Instant hotDealEndAt;

  @Builder
  private PatchHotDealProductRequest(
      String userSub,
      String productId,
      Instant hotDealStartAt,
      Instant hotDealEndAt) {
    this.userSub = DomainAssert.requireNonBlank("userSub", userSub);
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    if (hotDealStartAt == null && hotDealEndAt == null) {
      throw new IllegalArgumentException("at least one hot deal field is required");
    }
    if (hotDealStartAt != null && hotDealEndAt != null && !hotDealStartAt.isBefore(hotDealEndAt)) {
      throw new IllegalArgumentException("hotDealStartAt must be before hotDealEndAt");
    }
    this.hotDealStartAt = hotDealStartAt;
    this.hotDealEndAt = hotDealEndAt;
  }

  public static PatchHotDealProductRequest of(
      String userSub,
      String productId,
      Instant hotDealStartAt,
      Instant hotDealEndAt) {
    return PatchHotDealProductRequest.builder()
        .userSub(userSub)
        .productId(productId)
        .hotDealStartAt(hotDealStartAt)
        .hotDealEndAt(hotDealEndAt)
        .build();
  }
}
