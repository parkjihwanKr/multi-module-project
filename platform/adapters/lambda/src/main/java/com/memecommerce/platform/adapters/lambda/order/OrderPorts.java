package com.memecommerce.platform.adapters.lambda.order;

import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.order.app.factory.OrderApplicationServiceFactory;
import com.memecommerce.order.app.factory.OrderPolicyFactory;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.service.OrderApplicationServiceV2;
import com.memecommerce.order.infra.factory.OrderPaidProcessorServiceFactory;
import com.memecommerce.order.infra.factory.OrderQueueServiceFactory;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.infra.factory.OrderTxnRepositoryFactory;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.inventory.InventoryPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.reservation.ReservationPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;

public final class OrderPorts {

  /**
   * ReservationService는 Order 도메인 wiring 전체에서 단 1회 생성 후 공유
   * OrderService, OrderPolicies, PaidProcessor, ApplicationService 모두 동일 인스턴스를 봐야 안전
   */
  private static final InventoryReservationServiceV1 RESERVATION_SERVICE
      = ReservationPorts.inventoryReservationService();

  private static final OrderServiceV1 ORDER_SERVICE = createOrderService();
  private static final OrderPolicies ORDER_POLICIES = createOrderPolicies();
  private static final OrderPaidProcessorServiceV1 ORDER_PAID_PROCESSOR_SERVICE = createPaidProcessorService();
  private static final OrderQueueServiceV1 ORDER_QUEUE_SERVICE = createOrderQueueService();
  private static final OrderApplicationServiceV2 ORDER_APPLICATION_SERVICE = createOrderApplicationService();

  private OrderPorts() {}

  private static OrderServiceV1 createOrderService() {
    return OrderServiceFactory.fromEnv(RESERVATION_SERVICE);
  }

  private static OrderPolicies createOrderPolicies() {
    return OrderPolicyFactory.fromEnv(RESERVATION_SERVICE);
  }

  private static OrderTxnRepositoryV1 createOrderTxnRepository() {
    return OrderTxnRepositoryFactory.fromEnv();
  }

  private static OrderPaidProcessorServiceV1 createPaidProcessorService() {
    ProductServiceV1 productService = ProductPorts.productService();
    return OrderPaidProcessorServiceFactory.fromEnv(productService, RESERVATION_SERVICE);
  }

  private static OrderQueueServiceV1 createOrderQueueService() {
    return OrderQueueServiceFactory.fromEnv();
  }

  private static OrderApplicationServiceV2 createOrderApplicationService() {
    UserServiceV1 userService = UserPorts.userService();
    ProductServiceV1 productService = ProductPorts.productService();
    InventoryServiceV1 inventoryService = InventoryPorts.inventoryService();

    OrderTxnRepositoryV1 orderTxnRepository = createOrderTxnRepository();

    return OrderApplicationServiceFactory.create(
        ORDER_POLICIES, ORDER_SERVICE, userService, productService,
        inventoryService, RESERVATION_SERVICE, orderTxnRepository
    );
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

  public static OrderPolicies orderPolicies() {
    return ORDER_POLICIES;
  }

  public static InventoryReservationServiceV1 reservationService() {
    return RESERVATION_SERVICE;
  }
}
