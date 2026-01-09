package com.memecommerce.order.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderView {

  private String id;
  private String productId;
  private Number quantity;
  private String productOwnerNickname;
  private String orderedNickname;
  private Boolean overwriteExisting;
  private String orderStatus;
  private String idempotencyKey;
  private Instant reservationExpiredAt;

  private Number totalPrice;
  private Instant createdAt;
  private Instant paidAt;
  private Instant cancelledAt;
  private String cancelReason;
  private String paymentProvider;
  private String paymentMethod;

  private String productName;

  public static OrderView toView(
      String id, String productId, Long quantity,
      String productOwnerNickname, String orderedNickname,
      String idempotencyKey, String orderStatus) {

    return OrderView.builder()
        .id(id)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .productOwnerNickname(productOwnerNickname)
        .orderedNickname(orderedNickname)
        .build();
  }

  public static OrderView toCancelView(
      String id, String productId, Long quantity, String orderStatus) {

    return OrderView.builder()
        .id(id)
        .productId(productId)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .build();
  }

  public static OrderView toIdempotencyKeyView(
      String id, String idempotencyKey,
      Instant reservationExpiredAt, boolean overwriteExisting) {

    return OrderView.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .reservationExpiredAt(reservationExpiredAt)
        .overwriteExisting(overwriteExisting)
        .build();
  }

  public static PageResult<OrderView> toMyPageView(PageResult<Order> currentPage) {
    if (currentPage == null || currentPage.getItems() == null) {
      return PageResult.of(Collections.emptyList(), null);
    }

    List<OrderView> items = currentPage.getItems().stream()
        .map(OrderView::fromMyPageOrder)
        .collect(Collectors.toList());

    return PageResult.of(items, currentPage.getNextCursor());
  }

  private static OrderView fromMyPageOrder(Order order) {
    if (order == null) return null;

    return OrderView.builder()
        .id(order.getId())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        // TODO : 여기 sub로 바꿔놨는데, 이후에 확인해봐야함.
        .productOwnerNickname(order.getProductOwnerSub())
        .orderedNickname(order.getOrderedSub())
        .orderStatus(order.getStatus() != null ? order.getStatus().name() : null)
        .totalPrice(order.getTotalPrice())
        .createdAt(order.getCreatedAt())
        .paidAt(order.getPaidAt())
        .cancelledAt(order.getCancelledAt())
        .cancelReason(order.getCancelReason())
        .paymentProvider(order.getPaymentProvider())
        .paymentMethod(order.getPaymentMethod())
        .build();
  }
}
