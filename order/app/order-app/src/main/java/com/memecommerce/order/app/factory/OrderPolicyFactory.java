package com.memecommerce.order.app.factory;

import com.memecommerce.order.app.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;

public final class OrderPolicyFactory {
  private OrderPolicyFactory() {}

  public static OrderPolicies fromEnv(InventoryReservationServiceV1 reservationService){
    PrepareOrderPolicyV1 prepareOrderPolicy = fromPrepareEnv(reservationService);
    CreateOrderPolicyV1 createOrderPolicy = fromCreateEnv(reservationService);
    CancelOrderPolicyV1 cancelOrderPolicy = fromCancelEnv(reservationService);
    return new OrderPolicies(prepareOrderPolicy, createOrderPolicy, cancelOrderPolicy);
  }

  public static PrepareOrderPolicyV1 fromPrepareEnv(InventoryReservationServiceV1 reservationService) {
    return new PrepareOrderPolicyImplV1(reservationService);
  }

  public static CreateOrderPolicyV1 fromCreateEnv(InventoryReservationServiceV1 reservationService) {
    return new CreateOrderPolicyImplV1(reservationService);
  }

  public static CancelOrderPolicyV1 fromCancelEnv(InventoryReservationServiceV1 reservationService) {
    return new CancelOrderPolicyImplV1(reservationService);
  }
}

