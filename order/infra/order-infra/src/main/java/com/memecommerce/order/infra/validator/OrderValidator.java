package com.memecommerce.order.infra.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.time.Instant;

public class OrderValidator {

  public void validDeleteOrRestore(String id, Instant now){
    if (id == null || id.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
  }

  public void validateCreate(Object order) {
    if (order == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validateId(String fieldName, String id) {
    if (id == null || id.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
  }

  public void validateFindById(String id) {
    validateId("id", id);
  }

  public void validateFindByIdempotencyKey(String idempotencyKey) {
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }

  public void validateExistingOrder(String productId, String orderedSub) {
    if (productId == null || productId.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (orderedSub == null || orderedSub.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validateProductPaidUntil(String productId, Instant paidUntil) {
    if (productId == null || productId.isBlank() || paidUntil == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validatePageRequest(String ownerFieldName, String ownerValue, Object pageRequest) {
    if (ownerValue == null || ownerValue.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (pageRequest == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validatePrepare(DraftPrepareCommand command, Instant now) {
    requireCommand(command, now);
  }

  public void validatePatch(PatchTxnCommand command, Instant now) {
    requireCommand(command, now);
  }

  public void validatePaymentConfirmedOutbox(PatchTxnCommand command, Instant now) {
    requireCommand(command, now);
    requireNonBlank(command.getOrderId());
    requireNonBlank(command.getIdempotencyKey());
    requireNonBlank(command.getProductId());
    requireNonBlank(command.getOrderedSub());
    requireNonBlank(command.getPaymentId());
    requireNonBlank(command.getPaymentKey());
    if (command.getQuantity() <= 0 || command.getAmount() == null || command.getAmount() <= 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validateCancel(CancelTxnCommand command, Instant now) {
    requireCommand(command, now);
  }

  public void validateOutbox(PrepareOutboxCommand command, Instant now) {
    requireCommand(command, now);
  }

  public void validateRefund(RefundSyncOrderCommand command, Instant now) {
    requireCommand(command, now);
  }

  public void validateDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    if (command == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    validDeleteOrRestore(command.getId(), now);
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
