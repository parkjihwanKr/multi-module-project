package com.memecommerce.mypage.app;

import com.memecommerce.cart.port.export.service.CartQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse.OrderSummaryHistoryResponse;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderHistorySummarySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummarySnapshot;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.MyPageUserIdentitySnapshot;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MyPageApplicationServiceImplV1 implements MyPageApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final CartQueryOutboundPortV1 cartQueryOutboundPort;
  private final PromotionQueryOutboundPortV1 promotionQueryOutboundPort;
  private final OrderOutboundPortV1 orderQueryOutboundPort;
  @Override
  public GetMyPageResponse getMyPage(GetMyPageRequest request){
    // 1) 마이 페이지에서 다른 DB들 요청
    MyPageUserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getMyPageIdentitySnapshot(request.getSub());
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

    // 2) 마이 페이지 최종 응답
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
            .map(this::toOrderHistorySummaryMap)
            .toList())
        .build();
  }

  private Map<String, Object> toOrderHistorySummaryMap(
      OrderHistorySummarySnapshot snapshot) {
    Map<String, Object> history = new LinkedHashMap<>();
    history.put("id", snapshot.getId());
    history.put("orderedSub", snapshot.getOrderedSub());
    history.put("orderType", snapshot.getOrderType());
    history.put("targetId", snapshot.getTargetId());
    history.put("itemName", snapshot.getItemName());
    history.put("itemCoverImageKey", snapshot.getItemCoverImageKey());
    history.put("status", snapshot.getStatus());
    history.put("totalPrice", snapshot.getTotalPrice());
    history.put("quantity", snapshot.getQuantity());
    history.put("createdAt", snapshot.getCreatedAt());
    history.put("paidAt", snapshot.getPaidAt());
    history.put("updatedAt", snapshot.getUpdatedAt());
    return history;
  }
}
