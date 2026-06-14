package com.memecommerce.order.port.usecase.general.command;

import lombok.Builder;
import lombok.Getter;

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
}
