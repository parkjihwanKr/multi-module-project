package com.memecommerce.order.infra.ddb.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;

public final class OrderLinesCommandMapper {
  private OrderLinesCommandMapper() {}
  public static Order toDraft(PrepareOrderLinesCommand command) {
    return Order.builder().id(command.id()).totalPrice(command.totalPrice()).quantity(command.quantity())
        .orderedSub(command.orderedSub()).idempotencyKey(command.idempotencyKey())
        .itemOwnerSub(singleProductSeller(command))
        .targetId(command.lines().size() == 1 ? command.lines().get(0).targetId() : command.id())
        .recipientName(command.recipientName()).recipientPhoneNumber(command.recipientPhoneNumber())
        .recipientAddress(command.recipientAddress()).shippingMemo(command.shippingMemo())
        .lines(command.lines().stream().map(line -> OrderLine.builder().targetType(line.targetType())
            .targetId(line.targetId()).quantity(line.quantity()).unitPrice(line.unitPrice())
            .totalPrice(line.totalPrice()).cartItemId(line.cartItemId())
            .targetItemColor(line.targetItemColor()).targetItemSize(line.targetItemSize())
            .reservationId(line.reservationId()).sellerId(line.sellerId()).build()).toList()).build();
  }

  private static String singleProductSeller(PrepareOrderLinesCommand command) {
    if (command.lines().isEmpty()) return null;
    String seller = command.lines().get(0).sellerId();
    if (seller == null) return null;
    return command.lines().stream().allMatch(line -> line.targetType() == com.memecommerce.order.domain.entity.OrderType.PRODUCT
        && seller.equals(line.sellerId())) ? seller : null;
  }
}
