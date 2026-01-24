package com.memecommerce.order.app.factory;

import com.memecommerce.order.app.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyV1;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;

public final class OrderPolicyFactory {
  private OrderPolicyFactory() {}

  public static OrderPolicies fromEnv(
      InventoryReservationOutboundPortV1 inventoryReservationOutboundPort){
    PrepareOrderPolicyV1 prepareOrderPolicy = fromPrepareEnv();
    CreateOrderPolicyV1 createOrderPolicy
        = fromCreateEnv(inventoryReservationOutboundPort);
    CancelOrderPolicyV1 cancelOrderPolicy = fromCancelEnv();
    UpdateOrderPolicyV1 updateOrderPolicy
        = fromUpdateEnv(inventoryReservationOutboundPort);

    return new OrderPolicies(
        prepareOrderPolicy, createOrderPolicy, cancelOrderPolicy, updateOrderPolicy);
  }

  public static PrepareOrderPolicyV1 fromPrepareEnv() {
    return new PrepareOrderPolicyImplV1();
  }

  public static CreateOrderPolicyV1 fromCreateEnv(
      InventoryReservationOutboundPortV1 inventoryReservationOutboundPort) {
    return new CreateOrderPolicyImplV1(inventoryReservationOutboundPort);
  }

  public static CancelOrderPolicyV1 fromCancelEnv() {
    return new CancelOrderPolicyImplV1();
  }

  public static UpdateOrderPolicyV1 fromUpdateEnv(
      InventoryReservationOutboundPortV1 inventoryReservationOutboundPort) {
    return new UpdateOrderPolicyImplV1(inventoryReservationOutboundPort);
  }
}

