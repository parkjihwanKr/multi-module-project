package com.memecommerce.inventory.app.consumer.event;

import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import java.util.Objects;
import java.util.function.Consumer;

/** 재고 변경 이벤트의 상품 상태 동기화를 Product BC에 위임한다. */
public final class InventoryStockStatusApplicationService implements Consumer<String> {
  private final ProductCommandOutboundPortV1 productPort;

  public InventoryStockStatusApplicationService(ProductCommandOutboundPortV1 productPort) {
    this.productPort = Objects.requireNonNull(productPort);
  }

  @Override
  public void accept(String inventoryId) {
    String productId = inventoryId.split("#", -1)[0];
    productPort.synchronizeStockStatus(productId);
  }
}
