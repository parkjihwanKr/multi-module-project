package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.payment.domain.entity.Payment;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmTxnCommand {
  private final Payment payment;
  private final String orderId;
  private final String idempotencyKey;
}
