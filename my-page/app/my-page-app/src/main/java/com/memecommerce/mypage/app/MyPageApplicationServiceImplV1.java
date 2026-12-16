package com.memecommerce.mypage.app;

import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse.OrderSummaryHistoryResponse;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse.OrderHistoryResponse;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderHistorySummarySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummarySnapshot;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.MyPageUserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MyPageApplicationServiceImplV1 implements MyPageApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final CartOutboundPortV1 cartQueryOutboundPort;
  private final PromotionQueryOutboundPortV1 promotionQueryOutboundPort;
  private final OrderOutboundPortV1 orderQueryOutboundPort;
  @Override
  public GetMyPageResponse getMyPage(GetMyPageRequest request){
    // 1) 인증된 사용자의 프로필 조회
    MyPageUserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getMyPageIdentitySnapshot(request.getSub());
    // 2) 각 BC의 조회 포트로 요약 수와 최근 주문 조회
    Integer myCartTotalCount = cartQueryOutboundPort.getMyCartTotalCount(
        userIdentitySnapshot.getSub());
    Integer myProductTotalCount = productQueryOutboundPort.getMyProductTotalCount(
        userIdentitySnapshot.getSub());
    Integer myPromotionTotalCount = promotionQueryOutboundPort.getMyPromotionTotalCount(
        userIdentitySnapshot.getSub());
    Integer myEmojiTotalCount = emojiQueryOutboundPort.getMyEmojiTotalCount(
        userIdentitySnapshot.getSub());
    Integer myMemeEmojiTotalCount = memeEmojiQueryOutboundPort.getMyMemeEmojiTotalCount(
        userIdentitySnapshot.getSub());
    OrderSummaryHistorySnapshot orderSummaryHistorySnapshot
        = orderQueryOutboundPort.getSummaryHistorySnapshotBySub(userIdentitySnapshot.getSub());

    // 3) 화면에서 사용하는 응답 계약으로 변환
    return GetMyPageResponse.from(
        userIdentitySnapshot.getSub(),
        userIdentitySnapshot.getNickname(),
        userIdentitySnapshot.getRole(),
        userIdentitySnapshot.getName(),
        userIdentitySnapshot.getPhoneNumber(),
        userIdentitySnapshot.getEmail(),
        userIdentitySnapshot.getAddress(),
        toOrderSummaryHistoryResponse(orderSummaryHistorySnapshot),
        myCartTotalCount,
        myProductTotalCount,
        myPromotionTotalCount,
        myEmojiTotalCount,
        myMemeEmojiTotalCount);
  }

  private OrderSummaryHistoryResponse toOrderSummaryHistoryResponse(
      OrderSummaryHistorySnapshot snapshot) {
    if (snapshot == null) {
      return OrderSummaryHistoryResponse.empty();
    }

    OrderSummarySnapshot summary = snapshot.getSummary();

    return OrderSummaryHistoryResponse.builder()
        .totalCount(summary.getTotalCount())
        .prepareCount(summary.getPrepareCount())
        .paymentPendingCount(summary.getPaymentPendingCount())
        .paidCount(summary.getPaidCount())
        .shippingCount(summary.getShippingCount())
        .completedCount(summary.getCompletedCount())
        .rejectedCount(summary.getRejectedCount())
        .refundingCount(summary.getRefundingCount())
        .cancelledCount(summary.getCancelledCount())
        .refundedCount(summary.getRefundedCount())
        .deletedCount(summary.getDeletedCount())
        .updatedAt(summary.getUpdatedAt())
        .histories(snapshot.getHistories().stream()
            .map(this::toOrderHistoryResponse)
            .toList())
        .build();
  }

  private OrderHistoryResponse toOrderHistoryResponse(
      OrderHistorySummarySnapshot snapshot) {
    return OrderHistoryResponse.builder()
        .id(snapshot.getId())
        .orderedSub(snapshot.getOrderedSub())
        .orderType(snapshot.getOrderType())
        .targetId(snapshot.getTargetId())
        .itemName(snapshot.getItemName())
        .itemCoverImageKey(snapshot.getItemCoverImageKey())
        .status(snapshot.getStatus())
        .totalPrice(snapshot.getTotalPrice())
        .quantity(snapshot.getQuantity())
        .createdAt(snapshot.getCreatedAt())
        .paidAt(snapshot.getPaidAt())
        .updatedAt(snapshot.getUpdatedAt())
        .build();
  }
}
