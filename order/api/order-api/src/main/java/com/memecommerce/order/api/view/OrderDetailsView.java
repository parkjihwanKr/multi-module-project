package com.memecommerce.order.api.view;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDetailsView {

  private OrderView order;
  private ProductThumbnailSnapshot productThumbnail;

  public static OrderDetailsView from(
      Order order, ProductThumbnailSnapshot productThumbnailView) {
    return OrderDetailsView.builder()
        .order(OrderView.toView(
            order.getId(), order.getProductId(), order.getQuantity(),
            order.getProductOwnerSub(), order.getOrderedSub(),
            order.getIdempotencyKey(), order.getStatus().getCode()))
        .productThumbnail(productThumbnailView)
        .build();
  }

  public static List<OrderDetailsView> from(
      List<Order> orders, List<ProductThumbnailSnapshot> productThumbnailViews) {
    if (orders == null || orders.isEmpty()) {
      return List.of();
    }

    // productId -> thumbnail 매핑
    Map<String, ProductThumbnailSnapshot> thumbnailMap = new HashMap<>();
    if (productThumbnailViews != null) {
      for (ProductThumbnailSnapshot thumbnail : productThumbnailViews) {
        if (thumbnail == null || thumbnail.getId() == null) continue;
        thumbnailMap.put(thumbnail.getId(), thumbnail);
      }
    }

    List<OrderDetailsView> result = new ArrayList<>(orders.size());
    for (Order order : orders) {
      if (order == null) continue;
      ProductThumbnailSnapshot thumbnail = thumbnailMap.get(order.getProductId());
      result.add(from(order, thumbnail));
    }

    return result;
  }
}
