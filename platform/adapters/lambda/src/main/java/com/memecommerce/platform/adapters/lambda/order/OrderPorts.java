package com.memecommerce.platform.adapters.lambda.order;

import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.order.app.factory.OrderApplicationServiceFactory;
import com.memecommerce.order.app.factory.PrepareOrderPolicyFactory;
import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.order.app.service.OrderApplicationServiceV2;
import com.memecommerce.order.infra.factory.OrderPaidProcessorServiceFactory;
import com.memecommerce.order.infra.factory.OrderQueueServiceFactory;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.infra.factory.OrderTxnRepositoryFactory;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.platform.adapters.lambda.inventory.InventoryPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.reservation.ReservationPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;

public final class OrderPorts {
  private static final OrderServiceV1 ORDER_SERVICE = create();
  private static final PrepareOrderPolicyV1 PREPARE_ORDER_POLICY = createPrepareOrderPolicy();
  private static final OrderPaidProcessorServiceV1 ORDER_PAID_PROCESSOR_SERVICE = createPaidProcessorService();
  private static final OrderQueueServiceV1 ORDER_QUEUE_SERVICE = createOrderQueueService();
  private static final OrderApplicationServiceV2 ORDER_APPLICATION_SERVICE = createOrderApplicationService();
  private OrderPorts() {}

  private static OrderServiceV1 create() {
    InventoryReservationServiceV1 reservationService
        = ReservationPorts.inventoryReservationService();
    return OrderServiceFactory.fromEnv(reservationService);
  }

  private static PrepareOrderPolicyV1 createPrepareOrderPolicy() {
    InventoryReservationServiceV1 reservationService
        = ReservationPorts.inventoryReservationService();
    return PrepareOrderPolicyFactory.fromEnv(reservationService);
  }

  private static OrderTxnRepositoryV1 createOrderTxnRepository() {
    return OrderTxnRepositoryFactory.fromEnv();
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

  private static OrderApplicationServiceV2 createOrderApplicationService(){
    UserServiceV1 userService = UserPorts.userService();
    ProductServiceV1 productService = ProductPorts.productService();
    InventoryServiceV1 inventoryService = InventoryPorts.inventoryService();
    InventoryReservationServiceV1 reservationService
        = ReservationPorts.inventoryReservationService();

    OrderTxnRepositoryV1 orderTxnRepository = createOrderTxnRepository();

    return OrderApplicationServiceFactory.create(
        PREPARE_ORDER_POLICY, ORDER_SERVICE, userService, productService,
        inventoryService, reservationService, orderTxnRepository);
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
  public static OrderApplicationServiceV2 orderApplicationService() {
    return ORDER_APPLICATION_SERVICE;
  }

  public static PrepareOrderPolicyV1 prepareOrderPolicy() {
    return PREPARE_ORDER_POLICY;
  }
}

