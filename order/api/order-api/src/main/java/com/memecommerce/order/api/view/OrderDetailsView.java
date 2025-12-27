package com.memecommerce.order.api.view;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.product.port.view.ProductThumbnailView;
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
  private ProductThumbnailView productThumbnail;

  public static OrderDetailsView from(
      Order order, ProductThumbnailView productThumbnailView) {
    return OrderDetailsView.builder()
        .order(OrderView.toView(
            order.getId(), order.getProductId(), order.getQuantity(),
            order.getProductOwnerSub(), order.getOrderedSub(),
            order.getIdempotencyKey(), order.getStatus().getCode()))
        .productThumbnail(productThumbnailView)
        .build();
  }
}
