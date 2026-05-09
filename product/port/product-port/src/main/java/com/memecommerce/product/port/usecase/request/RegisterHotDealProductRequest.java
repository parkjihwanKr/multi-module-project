package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterHotDealProductRequest {
  private final String userSub;
  private final String productId;
  private final Instant hotDealStartAt;
  private final Instant hotDealEndAt;

  @Builder
  private RegisterHotDealProductRequest(
      String userSub,
      String productId,
      Instant hotDealStartAt,
      Instant hotDealEndAt) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.hotDealStartAt = ValidationAssert.requireNonNull("hotDealStartAt", hotDealStartAt);
    this.hotDealEndAt = ValidationAssert.requireNonNull("hotDealEndAt", hotDealEndAt);
    if (!this.hotDealStartAt.isBefore(this.hotDealEndAt)) {
      throw new IllegalArgumentException("핫딜 시작 날짜는 종료 날짜보다 빠를 수 없습니다.");
    }
  }

  public static RegisterHotDealProductRequest of(
      String userSub, String productId,
      Instant hotDealStartAt, Instant hotDealEndAt) {
    return RegisterHotDealProductRequest.builder()
        .userSub(userSub)
        .productId(productId)
        .hotDealStartAt(hotDealStartAt)
        .hotDealEndAt(hotDealEndAt)
        .build();
  }
}
