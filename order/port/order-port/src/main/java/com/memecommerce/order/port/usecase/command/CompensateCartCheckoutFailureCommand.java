package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.usecase.checkout.CheckOutOrderItemCommand;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CompensateCartCheckoutFailureCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String orderedSub;
  private final List<CheckOutOrderItemCommand> checkoutItems;

  @Builder
  private CompensateCartCheckoutFailureCommand(
      String orderId,
      String idempotencyKey,
      String orderedSub,
      List<CheckOutOrderItemCommand> checkoutItems) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.checkoutItems =
        List.copyOf(ValidationAssert.requireNonNull("checkoutItems", checkoutItems));
  }

  public static CompensateCartCheckoutFailureCommand of(
      String orderId,
      String idempotencyKey,
      String orderedSub,
      List<CheckOutOrderItemCommand> checkoutItems) {
    return CompensateCartCheckoutFailureCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .orderedSub(orderedSub)
        .checkoutItems(checkoutItems)
        .build();
  }
}
