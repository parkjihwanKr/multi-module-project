package com.memecommerce.order.infra.factory;

import com.memecommerce.order.infra.service.OrderPaidProcessorServiceImplV1;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;

public final class OrderPaidProcessorServiceFactory {

  private static volatile OrderPaidProcessorServiceV1 SINGLETON;

  private OrderPaidProcessorServiceFactory() {}

  public static OrderPaidProcessorServiceV1 fromEnv(
      ProductServiceV1 productService, InventoryReservationServiceV1 reservationService) {
    if (SINGLETON == null) {
      synchronized (OrderPaidProcessorServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(productService, reservationService);
        }
      }
    }
    return SINGLETON;
  }

  private static OrderPaidProcessorServiceV1 build(
      ProductServiceV1 productService,
      InventoryReservationServiceV1 reservationService) {
    return new OrderPaidProcessorServiceImplV1(
        productService, reservationService);
  }
}
