package com.memecommerce.cart.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCartItemQuantityCommand {

  private final String id;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;
  private final Long expectedVer;

  @Builder
  private PatchCartItemQuantityCommand(
      String id, long quantity, BigDecimal unitPrice, Long expectedVer) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.unitPrice = ValidationAssert.requireNonNegative("unitPrice", unitPrice);
    this.totalPrice = this.unitPrice.multiply(BigDecimal.valueOf(this.quantity));
    this.expectedVer = ValidationAssert.requireNonNull("expectedVer", expectedVer);
  }

  public static PatchCartItemQuantityCommand of(
      String id, long quantity, BigDecimal unitPrice, Long expectedVer) {
    return PatchCartItemQuantityCommand.builder()
        .id(id)
        .quantity(quantity)
        .unitPrice(unitPrice)
        .expectedVer(expectedVer)
        .build();
  }
}
