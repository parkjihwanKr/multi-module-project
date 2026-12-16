package com.memecommerce.mypage.app;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderHistorySummarySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummarySnapshot;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.MyPageUserIdentitySnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

class MyPageApplicationServiceTest {
  private final UserQueryOutboundPortV1 users = mock(UserQueryOutboundPortV1.class);
  private final ProductQueryOutboundPortV1 products = mock(ProductQueryOutboundPortV1.class);
  private final EmojiQueryOutboundPortV1 emojis = mock(EmojiQueryOutboundPortV1.class);
  private final MemeEmojiQueryOutboundPortV1 memeEmojis = mock(MemeEmojiQueryOutboundPortV1.class);
  private final CartOutboundPortV1 carts = mock(CartOutboundPortV1.class);
  private final PromotionQueryOutboundPortV1 promotions = mock(PromotionQueryOutboundPortV1.class);
  private final OrderOutboundPortV1 orders = mock(OrderOutboundPortV1.class);
  private final MyPageApplicationServiceImplV1 service = new MyPageApplicationServiceImplV1(
      users, products, emojis, memeEmojis, carts, promotions, orders);

  private void user() {
    when(users.getMyPageIdentitySnapshot("user-sub")).thenReturn(MyPageUserIdentitySnapshot.of(
        "user-sub", "밈냥이", "USER", "이름", "01012345678", "user@example.com", "서울"));
  }

  @Test
  void combinesProfileCountsAndTypedRecentOrders() {
    user();
    when(carts.getMyCartTotalCount("user-sub")).thenReturn(7);
    when(products.getMyProductTotalCount("user-sub")).thenReturn(12);
    when(promotions.getMyPromotionTotalCount("user-sub")).thenReturn(6);
    when(emojis.getMyEmojiTotalCount("user-sub")).thenReturn(8);
    when(memeEmojis.getMyMemeEmojiTotalCount("user-sub")).thenReturn(20);
    when(orders.getSummaryHistorySnapshotBySub("user-sub")).thenReturn(
        OrderSummaryHistorySnapshot.builder()
            .summary(OrderSummarySnapshot.builder().totalCount(23).paidCount(2).build())
            .histories(List.of(OrderHistorySummarySnapshot.builder()
                .id("order-1").orderedSub("user-sub").orderType("PRODUCT").targetId("product-1")
                .itemName("밈 키링").status("PREPARE").totalPrice("4200").quantity(1L)
                .createdAt("2026-10-10T00:00:00Z").updatedAt("2026-10-10T00:00:00Z")
                .build()))
            .build());

    var response = service.getMyPage(GetMyPageRequest.of("user-sub"));

    assertEquals("밈냥이", response.getNickname());
    assertEquals("USER", response.getRole());
    assertEquals("user@example.com", response.getEmail());
    assertEquals(7, response.getMyCartTotalCount());
    assertEquals(12, response.getMyProductTotalCount());
    assertEquals(6, response.getMyPromotionTotalCount());
    assertEquals(28, response.getMyEmojiTotalCount() + response.getMyMemeEmojiTotalCount());
    assertEquals(23, response.getOrderSummaryHistorySnapshot().getTotalCount());
    assertEquals(2, response.getOrderSummaryHistorySnapshot().getPaidCount());
    var history = response.getOrderSummaryHistorySnapshot().getHistories().get(0);
    assertEquals("order-1", history.getId());
    assertEquals("4200", history.getTotalPrice());
    assertEquals("2026-10-10T00:00:00Z", history.getCreatedAt());
    assertNull(history.getPaidAt());
    assertNull(history.getItemCoverImageKey());
    verify(orders).getSummaryHistorySnapshotBySub("user-sub");
  }

  @Test
  void noOrdersReturnsZeroCountsAndEmptyList() {
    user();
    when(orders.getSummaryHistorySnapshotBySub("user-sub"))
        .thenReturn(OrderSummaryHistorySnapshot.builder().build());
    var response = service.getMyPage(GetMyPageRequest.of("user-sub"));
    assertEquals(0, response.getOrderSummaryHistorySnapshot().getTotalCount());
    assertTrue(response.getOrderSummaryHistorySnapshot().getHistories().isEmpty());
    assertEquals(0, response.getMyCartTotalCount());
  }

  @Test
  void missingOrderSnapshotReturnsEmptyResponse() {
    user();
    assertTrue(service.getMyPage(GetMyPageRequest.of("user-sub"))
        .getOrderSummaryHistorySnapshot().getHistories().isEmpty());
  }

  @Test
  void missingUserStopsOtherDomainQueries() {
    when(users.getMyPageIdentitySnapshot("user-sub")).thenThrow(new IllegalStateException("회원 없음"));
    assertThrows(IllegalStateException.class, () -> service.getMyPage(GetMyPageRequest.of("user-sub")));
    verifyNoInteractions(products, emojis, memeEmojis, carts, promotions, orders);
  }

  @Test
  void requiresAuthenticatedSub() {
    assertThrows(IllegalArgumentException.class, () -> GetMyPageRequest.of(null));
    assertThrows(IllegalArgumentException.class, () -> GetMyPageRequest.builder().sub(" ").build());
  }
}
