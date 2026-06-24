package com.memecommerce.order.app.support;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderPaymentTargetReader {

  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;

  public ItemTargetSnapshot getTargetSnapshot(Order order) {
    switch (order.getOrderType()) {
      case PRODUCT -> {
        return ItemTargetSnapshot.productSnapshot(
            productQueryOutboundPort.getSnapshotById(order.getTargetId()));
      }
      case EMOJI -> {
        return ItemTargetSnapshot.emojiPackSnapshot(
            emojiQueryOutboundPort.getSnapshotById(order.getTargetId()));
      }
      case MEME_EMOJI -> {
        return ItemTargetSnapshot.memeEmojiPackSnapshot(
            memeEmojiQueryOutboundPort.getSnapshotById(order.getTargetId()));
      }
      default -> throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
  }

  public InventoryReservationSnapshot getInventoryReservationSnapshot(
      Order order,
      ItemTargetSnapshot itemTargetSnapshot) {
    if (!itemTargetSnapshot.requiresInventoryReservation()) {
      return null;
    }
    return inventoryReservationQueryOutboundPort.get(
        GetInventoryReservationQuery.of(order.getId(), order.getQuantity()));
  }
}
