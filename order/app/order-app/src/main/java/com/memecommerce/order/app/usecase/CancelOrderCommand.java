package com.memecommerce.order.app.usecase;

import com.memecommerce.order.domain.spec.OrderSpec;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class CancelOrderCommand {
  private final String orderedSub;
  private final String id;
  private final String productId;
  private final String idempotencyKey;
  private final Long quantity;
  private final String reason;
  // private final BigDecimal price;
  // private final String status;

  public static OrderSpec.Cancel toCancelSpec(CancelOrderCommand command){
    return OrderSpec.Cancel.builder()
        .id(command.getId())
        .productId(command.getProductId())
        //.price(command.getPrice())
        .quantity(command.getQuantity())
        .idempotencyKey(command.getIdempotencyKey())
        //.productStatus(command.getStatus())
        .orderedSub(command.getOrderedSub())
        .reason(command.getReason())
        .build();
  }
}
