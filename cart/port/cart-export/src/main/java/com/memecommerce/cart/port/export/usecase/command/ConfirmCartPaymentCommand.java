package com.memecommerce.cart.port.export.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;

public final class ConfirmCartPaymentCommand {
  private final String orderId;
  private final String orderedSub;
  private final List<Item> items;

  private ConfirmCartPaymentCommand(String orderId, String orderedSub, List<Item> items) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.items = List.copyOf(ValidationAssert.requireNonNull("items", items));
    if (this.items.isEmpty()) throw new IllegalArgumentException("장바구니 항목은 필수입니다.");
  }

  public static ConfirmCartPaymentCommand of(String orderId, String orderedSub, List<Item> items) {
    return new ConfirmCartPaymentCommand(orderId, orderedSub, items);
  }

  public String getOrderId() { return orderId; }
  public String getOrderedSub() { return orderedSub; }
  public List<Item> getItems() { return items; }

  public record Item(String cartItemId, String targetType, String targetId, long quantity) {
    public Item {
      ValidationAssert.requireNonBlank("cartItemId", cartItemId);
      ValidationAssert.requireNonBlank("targetType", targetType);
      ValidationAssert.requireNonBlank("targetId", targetId);
      ValidationAssert.requirePositive("quantity", quantity);
    }
  }
}
