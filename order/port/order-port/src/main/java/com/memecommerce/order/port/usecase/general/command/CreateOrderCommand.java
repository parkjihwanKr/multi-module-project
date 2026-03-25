package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.order.domain.spec.OrderSpec;
import lombok.Builder;
import lombok.Getter;

/**
 * Prepare 과정으로 응답이 id, idempotencyKey를 내려주기에,
 * 이에 따라, CreateOrderCommand 또한, client에서 보내주는 값으로 id/idempotencyKey를 알고 있는게 맞음.
 * */
@Getter
@Builder
public final class CreateOrderCommand {
  private final String id;
  private final String orderedSub;
  private final String productId;
  private final Long quantity;
  private final String idempotencyKey;
  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;
  private final Long amount;
  private final String currency;

  public static OrderSpec.Create toCreateSpec(CreateOrderCommand command){
    return OrderSpec.Create.builder()
        .id(command.getId())
        .productId(command.getProductId())
        .orderedSub(command.getOrderedSub())
        .quantity(command.getQuantity())
        .idempotencyKey(command.getIdempotencyKey())
        .paymentKey(command.getPaymentKey())
        .paymentProvider(command.getPaymentProvider())
        .paymentMethod(command.getPaymentMethod())
        .build();
  }
}
