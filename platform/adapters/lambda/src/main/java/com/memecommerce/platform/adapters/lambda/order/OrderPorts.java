package com.memecommerce.platform.adapters.lambda.order;

import com.memecommerce.order.infra.factory.OrderPaidProcessorServiceFactory;
import com.memecommerce.order.infra.factory.OrderQueueServiceFactory;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.reservation.ReservationPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;

public final class OrderPorts {
  private static final OrderServiceV1 ORDER_SERVICE = create();
  private static final OrderPaidProcessorServiceV1 ORDER_PAID_PROCESSOR_SERVICE = createPaidProcessorService();
  private static final OrderQueueServiceV1 ORDER_QUEUE_SERVICE = createOrderQueueService();

  private OrderPorts() {}

  private static OrderServiceV1 create() {
    InventoryReservationServiceV1 reservationService
        = ReservationPorts.inventoryReservationService();
    return OrderServiceFactory.fromEnv(reservationService);
  }

  private static OrderPaidProcessorServiceV1 createPaidProcessorService() {
    ProductServiceV1 productService = ProductPorts.productService();
    InventoryReservationServiceV1 reservationService
        = ReservationPorts.inventoryReservationService();
    return OrderPaidProcessorServiceFactory.fromEnv(
        productService, reservationService);
  }

  private static OrderQueueServiceV1 createOrderQueueService(){
    return OrderQueueServiceFactory.fromEnv();
  }

  public static OrderServiceV1 orderService() {
    return ORDER_SERVICE;
  }
  public static OrderPaidProcessorServiceV1 orderPaidProcessorService() {
    return ORDER_PAID_PROCESSOR_SERVICE;
  }
  public static OrderQueueServiceV1 orderQueueService() {
    return ORDER_QUEUE_SERVICE;
  }
}

