package com.memecommerce.cart.port.usecase.command;

import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCartCommand {

  private final String sub;
  private final CartItemType itemType;
  private final String itemId;
  private final String title;
  private final String thumbnailImageKey;
  private final BigDecimal unitPrice;
  private final Long quantity;
  @Builder
  private CreateCartCommand(
      String sub, CartItemType itemType, String itemId,
      String title, String thumbnailImageKey, BigDecimal unitPrice, Long quantity) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.itemType = ValidationAssert.requireNonNull("itemType", itemType);
    this.itemId = ValidationAssert.requireNonBlank("itemId", itemId);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.thumbnailImageKey
        = ValidationAssert.requireNonBlank("thumbnailImageKey", thumbnailImageKey);
    this.unitPrice = ValidationAssert.requireNonNegative("unitPrice", unitPrice);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
  }

  public static CreateCartCommand of(
      String sub, CartItemType cartItemType, String itemId,
      String title, String thumbnailImageKey, BigDecimal unitPrice, Long quantity){
    return CreateCartCommand.builder()
        .sub(sub)
        .itemType(cartItemType)
        .itemId(itemId)
        .title(title)
        .thumbnailImageKey(thumbnailImageKey)
        .unitPrice(unitPrice)
        .quantity(quantity)
        .build();
  }
}
