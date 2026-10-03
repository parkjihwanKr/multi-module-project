package com.memecommerce.order.app.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.order.app.prepare.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PrepareOrderLineApplicationServiceTest {
  private final PrepareOrderServiceV1 orders = mock(PrepareOrderServiceV1.class);
  private final UserQueryOutboundPortV1 users = mock(UserQueryOutboundPortV1.class);
  private final CommerceCatalogQueryOutboundPortV1 catalog =
      mock(CommerceCatalogQueryOutboundPortV1.class);
  private final PromotionQueryOutboundPortV1 promotions = mock(PromotionQueryOutboundPortV1.class);
  private final CartOutboundPortV1 carts = mock(CartOutboundPortV1.class);
  private PrepareOrderApplicationServiceImplV1 app;

  @BeforeEach
  void setUp() {
    app =
        new PrepareOrderApplicationServiceImplV1(
            new PrepareOrderPolicyImplV1(),
            orders,
            users,
            catalog,
            () -> promotions,
            () -> null,
            () -> null,
            () -> null,
            () -> null,
            carts);
    when(orders.getPreparedOrder(any())).thenReturn(Optional.empty());
    when(orders.prepareLines(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(catalog.getSnapshotByTarget(any(GetCommerceCatalogQuery.class)))
        .thenAnswer(
            invocation -> {
              GetCommerceCatalogQuery query = invocation.getArgument(0);
              return CommerceCatalogSnapshot.builder()
                  .targetId(query.getTargetId())
                  .targetType(query.getTargetType())
                  .price(price(query.getTargetId()))
                  .ownerSub("seller")
                  .status("ON_SALE")
                  .build();
            });
  }

  @Test
  void multipleProductsReserveEachLineAndMergeRepeatedProduct() {
    var response =
        app.prepareLine(
            request(
                List.of(
                    item("product-a", "PRODUCT", 2),
                    item("product-b", "PRODUCT", 3),
                    item("product-a", "PRODUCT", 1))));

    Order saved = savedOrder();
    assertEquals(2, saved.getLines().size());
    assertEquals(6, saved.getQuantity());
    assertEquals("900", response.getTotalPrice());
    assertEquals(3, saved.getLines().get(0).getQuantity());
    assertTrue(saved.getLines().stream().allMatch(line -> line.getReservationId() != null));
    verify(catalog, times(2)).getSnapshotByTarget(any());
  }

  @Test
  void cartCheckoutPreservesBothCartItemIdsInOrderLines() {
    when(carts.getSnapshot(any()))
        .thenReturn(
            List.of(
                cart("cart-product", "product-a", "PRODUCT"),
                cart("cart-emoji", "emoji-a", "EMOJI")));

    app.prepareLine(
        request(
            List.of(
                PrepareOrderLineRequest.Item.of(
                    "product-a", "PRODUCT", 2, price("product-a"), "cart-product"),
                PrepareOrderLineRequest.Item.of(
                    "emoji-a", "EMOJI", 1, price("emoji-a"), "cart-emoji"))));

    assertEquals(
        List.of("cart-product", "cart-emoji"),
        savedOrder().getLines().stream().map(OrderLine::getCartItemId).toList());
  }

  private static CartSnapshot cart(String cartId, String itemId, String type) {
    return CartSnapshot.builder()
        .id(cartId)
        .itemId(itemId)
        .itemType(type)
        .unitPrice("100")
        .userSub("buyer")
        .status("ACTIVE")
        .build();
  }

  @Test
  void multipleEmojisRemainSeparateWithoutInventoryReservation() {
    assertDigitalOrder("EMOJI");
  }

  @Test
  void multipleMemeEmojisRemainSeparateWithoutInventoryReservation() {
    assertDigitalOrder("MEME_EMOJI");
  }

  @Test
  void multipleMixedItemsKeepTypesTotalsAndProductOnlyReservations() {
    var response =
        app.prepareLine(
            request(
                List.of(
                    item("product-a", "PRODUCT", 2),
                    item("product-b", "PRODUCT", 1),
                    item("emoji-a", "EMOJI", 1),
                    item("emoji-b", "EMOJI", 1),
                    item("meme-a", "MEME_EMOJI", 1),
                    item("meme-b", "MEME_EMOJI", 1))));

    Order saved = savedOrder();
    assertEquals(6, response.getItems().size());
    assertEquals("800", response.getTotalPrice());
    assertEquals(7, saved.getQuantity());
    assertEquals(
        2, saved.getLines().stream().filter(line -> line.getReservationId() != null).count());
    assertEquals(
        2,
        saved.getLines().stream()
            .filter(line -> line.getTargetType() == OrderType.MEME_EMOJI)
            .count());
    assertEquals(
        2,
        saved.getLines().stream().filter(line -> line.getTargetType() == OrderType.EMOJI).count());
  }

  @Test
  void repeatedKeyReturnsExistingOrderWithoutAnotherWrite() {
    PrepareOrderLineRequest request = request(List.of(item("product-a", "PRODUCT", 2)));
    var first = app.prepareLine(request);
    Order saved = savedOrder();
    when(orders.getPreparedOrder(first.getOrderId())).thenReturn(Optional.of(saved));

    var second = app.prepareLine(request);

    assertEquals(first.getOrderId(), second.getOrderId());
    verify(orders, times(1)).prepareLines(any());
  }

  @Test
  void registrationTypesCannotJoinLineOrder() {
    for (String type : List.of("PROMOTION_REGISTRATION", "MEME_EMOJI_REGISTRATION")) {
      assertThrows(IllegalArgumentException.class, () -> item("registration", type, 1));
    }
    verify(orders, never()).prepareLines(any());
  }

  @Test
  void promotionRegistrationUsesSingleOrderFlow() {
    when(promotions.getPaymentSnapshot("promotion-1"))
        .thenReturn(
            Optional.of(
                new PromotionPaymentSnapshot(
                    "promotion-1",
                    "buyer",
                    "제목",
                    "설명",
                    BigDecimal.valueOf(1000),
                    "PAYMENT_PENDING")));
    prepareSingleRegistration(
        "promotion-1", "PROMOTION_REGISTRATION", OrderType.PROMOTION_REGISTRATION);
    verify(catalog, never()).getSnapshotByTarget(any());
  }

  @Test
  void memeEmojiRegistrationUsesSingleOrderFlow() {
    when(catalog.getSnapshotByTarget(any()))
        .thenReturn(
            CommerceCatalogSnapshot.builder()
                .targetId("meme-registration-1")
                .targetType("MEME_EMOJI_REGISTRATION")
                .price(BigDecimal.valueOf(1000))
                .ownerSub("buyer")
                .status("REGISTRATION_PENDING")
                .build());
    prepareSingleRegistration(
        "meme-registration-1", "MEME_EMOJI_REGISTRATION", OrderType.MEME_EMOJI_REGISTRATION);
    verify(promotions, never()).getPaymentSnapshot(any());
  }

  private void prepareSingleRegistration(
      String targetId, String targetType, OrderType expectedType) {
    when(orders.findPendingOrderByTargetIdAndOrderedSub(targetId, "buyer"))
        .thenReturn(Optional.empty());
    when(orders.prepare(any()))
        .thenAnswer(
            invocation -> {
              DraftPrepareCommand command = invocation.getArgument(0);
              return Order.builder()
                  .id(command.getCurrentOrderId())
                  .orderType(command.getOrderType())
                  .targetId(command.getTargetId())
                  .quantity(command.getQuantity())
                  .totalPrice(BigDecimal.valueOf(command.getTotalPrice()))
                  .status(OrderStatus.PAYMENT_PENDING)
                  .idempotencyKey(command.getIdempotencyKey())
                  .build();
            });
    var response =
        app.prepare(
            PrepareOrderRequest.of(
                "buyer",
                "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0",
                targetId,
                targetType,
                1,
                BigDecimal.valueOf(1000),
                false,
                false,
                null,
                null,
                null,
                null));
    assertEquals(targetId, response.getTargetId());
    ArgumentCaptor<DraftPrepareCommand> captor = ArgumentCaptor.forClass(DraftPrepareCommand.class);
    verify(orders).prepare(captor.capture());
    assertEquals(expectedType, captor.getValue().getOrderType());
    verify(orders, never()).prepareLines(any());
  }

  private void assertDigitalOrder(String type) {
    var response =
        app.prepareLine(request(List.of(item(type + "-a", type, 1), item(type + "-b", type, 1))));
    assertEquals(2, response.getItems().size());
    assertEquals("200", response.getTotalPrice());
    assertTrue(savedOrder().getLines().stream().allMatch(line -> line.getReservationId() == null));
  }

  @Test
  void temporaryAndFinalSoldOutProductsCannotPrepareOrders() {
    for (String status : List.of("TEMPORARILY_SOLD_OUT", "SOLD_OUT")) {
      when(catalog.getSnapshotByTarget(any()))
          .thenReturn(
              CommerceCatalogSnapshot.builder()
                  .targetId("product-a")
                  .targetType("PRODUCT")
                  .price(price("product-a"))
                  .ownerSub("seller")
                  .status(status)
                  .build());
      assertThrows(
          RuntimeException.class,
          () -> app.prepareLine(request(List.of(item("product-a", "PRODUCT", 1)))));
    }
    verify(orders, never()).prepareLines(any());
  }

  private Order savedOrder() {
    ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
    verify(orders, atLeastOnce()).prepareLines(captor.capture());
    return captor.getValue();
  }

  private static PrepareOrderLineRequest request(List<PrepareOrderLineRequest.Item> items) {
    return PrepareOrderLineRequest.of(
        "buyer",
        "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0",
        items,
        false,
        "수령인",
        "010-1234-5678",
        "서울",
        null);
  }

  private static PrepareOrderLineRequest.Item item(String id, String type, long quantity) {
    return PrepareOrderLineRequest.Item.of(id, type, quantity, price(id));
  }

  private static BigDecimal price(String id) {
    return BigDecimal.valueOf(id.equals("product-b") ? 200 : 100);
  }
}
