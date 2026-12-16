package com.memecommerce.order.infra.event.export.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import java.time.Instant;

public class OrderOutboundValidator {
  public void validatePaymentConfirmedOutbox(
      PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    requireCommand(command, now);
    requireNonBlank(command.getOrderId());
    requireNonBlank(command.getIdempotencyKey());
    requireNonBlank(command.getTargetId());
    requireNonBlank(command.getOrderedSub());
    requireNonBlank(command.getPaymentId());
    requireNonBlank(command.getPaymentKey());
    requireNonBlank(command.getCurrency());
    if (command.getProductQty() == null || command.getProductQty() <= 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (command.getAmount() == null || command.getAmount() <= 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validateFindById(String id) {
    if (id == null || id.isEmpty()) throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
  }

  public void validateProductPaidUntil(String productId, Instant paidUntil) {
    if (productId == null || productId.isBlank() || paidUntil == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validatePurchasedCatalogItemQuery(
      String orderedSub, String targetItemId, String currentOrderId) {
    requireNonBlank(orderedSub);
    requireNonBlank(targetItemId);
    requireNonBlank(currentOrderId);
  }

  public void validatePatchItemOwnerNickname(PatchItemOwnerNicknameCommand command, Instant now) {
    requireCommand(command, now);
    requireNonBlank(command.getItemOwnerSub());
    requireNonBlank(command.getItemOwnerNickname());
  }

  private void requireCommand(Object command, Instant now) {
    if (command == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (now == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
