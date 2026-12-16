package com.memecommerce.inventory.port.export.usecase.command;

import com.memecommerce.common.types.ProductInventoryKey;
import lombok.Getter;

@Getter
public final class CreateInventoryCommand {
  private final String productId;
  private final String color;
  private final String size;
  private final String inventoryId;
  private final long quantity;
  private final String sourceOutboxId;
  private CreateInventoryCommand(String productId, String color, String size, long quantity) {
    this(productId, color, size, quantity, null);
  }
  private CreateInventoryCommand(String productId, String color, String size, long quantity, String sourceOutboxId) {
    if (color == null || size == null) throw new IllegalArgumentException("재고 색상과 사이즈는 필수입니다.");
    if (quantity < 0) throw new IllegalArgumentException("재고 수량은 0 이상이어야 합니다.");
    this.productId = productId;
    this.color = ProductInventoryKey.option(color);
    this.size = ProductInventoryKey.sizeOption(size);
    this.inventoryId = ProductInventoryKey.of(productId, this.color, this.size);
    this.quantity = quantity;
    this.sourceOutboxId = sourceOutboxId;
  }
  public static CreateInventoryCommand of(String productId, String color, String size, long quantity) {
    return new CreateInventoryCommand(productId, color, size, quantity);
  }
  public static CreateInventoryCommand forFileWorkflow(String productId, String color, String size,
      long quantity, String sourceOutboxId) {
    com.memecommerce.common.contract.ValidationAssert.requireNonBlank("sourceOutboxId", sourceOutboxId);
    return new CreateInventoryCommand(productId, color, size, quantity, sourceOutboxId);
  }
}
