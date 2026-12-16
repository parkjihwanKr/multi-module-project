package com.memecommerce.mypage.contract.usecase.response;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPageResponse {
  private final String sub;
  private final String nickname;
  private final String role;
  private final String name;
  private final String phoneNumber;
  private final String email;
  private final String address;
  private final OrderSummaryHistoryResponse orderSummaryHistorySnapshot;
  private final Integer myCartTotalCount;
  private final Integer myProductTotalCount;
  private final Integer myPromotionTotalCount;
  private final Integer myEmojiTotalCount;
  private final Integer myMemeEmojiTotalCount;

  @Builder
  public GetMyPageResponse(
      String sub,
      String nickname,
      String role,
      String name,
      String phoneNumber,
      String email,
      String address,
      OrderSummaryHistoryResponse orderSummaryHistorySnapshot,
      Integer myCartTotalCount,
      Integer myProductTotalCount,
      Integer myPromotionTotalCount,
      Integer myEmojiTotalCount,
      Integer myMemeEmojiTotalCount) {
    this.sub = sub;
    this.nickname = nickname;
    this.role = role;
    this.name = name;
    this.phoneNumber = phoneNumber;
    this.email = email;
    this.address = address;
    this.orderSummaryHistorySnapshot = orderSummaryHistorySnapshot;
    this.myCartTotalCount = myCartTotalCount;
    this.myProductTotalCount = myProductTotalCount;
    this.myPromotionTotalCount = myPromotionTotalCount;
    this.myEmojiTotalCount = myEmojiTotalCount;
    this.myMemeEmojiTotalCount = myMemeEmojiTotalCount;
  }

  public static GetMyPageResponse from(
      String sub,
      String nickname,
      String role,
      String name,
      String phoneNumber,
      String email,
      String address,
      OrderSummaryHistoryResponse orderSummaryHistorySnapshot,
      Integer myCartTotalCount,
      Integer myProductTotalCount,
      Integer myPromotionTotalCount,
      Integer myEmojiTotalCount,
      Integer myMemeEmojiTotalCount) {
    return GetMyPageResponse.builder()
        .sub(sub)
        .nickname(nickname)
        .role(role)
        .name(name)
        .phoneNumber(phoneNumber)
        .email(email)
        .address(address)
        .orderSummaryHistorySnapshot(orderSummaryHistorySnapshot)
        .myCartTotalCount(myCartTotalCount)
        .myProductTotalCount(myProductTotalCount)
        .myPromotionTotalCount(myPromotionTotalCount)
        .myEmojiTotalCount(myEmojiTotalCount)
        .myMemeEmojiTotalCount(myMemeEmojiTotalCount)
        .build();
  }

  @Getter
  public static class OrderSummaryHistoryResponse {
    private final int totalCount;
    private final int prepareCount;
    private final int paymentPendingCount;
    private final int paidCount;
    private final int shippingCount;
    private final int completedCount;
    private final int rejectedCount;
    private final int refundingCount;
    private final int cancelledCount;
    private final int refundedCount;
    private final int deletedCount;
    private final String updatedAt;
    private final List<OrderHistoryResponse> histories;

    @Builder
    private OrderSummaryHistoryResponse(
        int totalCount,
        int prepareCount,
        int paymentPendingCount,
        int paidCount,
        int shippingCount,
        int completedCount,
        int rejectedCount,
        int refundingCount,
        int cancelledCount,
        int refundedCount,
        int deletedCount,
        String updatedAt,
        List<OrderHistoryResponse> histories) {
      this.totalCount = totalCount;
      this.prepareCount = prepareCount;
      this.paymentPendingCount = paymentPendingCount;
      this.paidCount = paidCount;
      this.shippingCount = shippingCount;
      this.completedCount = completedCount;
      this.rejectedCount = rejectedCount;
      this.refundingCount = refundingCount;
      this.cancelledCount = cancelledCount;
      this.refundedCount = refundedCount;
      this.deletedCount = deletedCount;
      this.updatedAt = updatedAt;
      this.histories = histories == null ? List.of() : List.copyOf(histories);
    }

    public static OrderSummaryHistoryResponse empty() {
      return OrderSummaryHistoryResponse.builder()
          .histories(List.of())
          .build();
    }
  }

  @Getter
  @Builder
  public static final class OrderHistoryResponse {
    private final String id;
    private final String orderedSub;
    private final String orderType;
    private final String targetId;
    private final String itemName;
    private final String itemCoverImageKey;
    private final String status;
    private final String totalPrice;
    private final Long quantity;
    private final String createdAt;
    private final String paidAt;
    private final String updatedAt;
  }
}
