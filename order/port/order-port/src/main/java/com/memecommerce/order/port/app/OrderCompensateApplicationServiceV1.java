package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.command.CompensatePrepareFailureCommand;
import com.memecommerce.order.port.usecase.command.ConfirmPaymentFailureCompensationCommand;

public interface OrderCompensateApplicationServiceV1 {
  void compensatePrepareFailure(CompensatePrepareFailureCommand command);
  void confirmFailure(ConfirmPaymentFailureCompensationCommand command);
}
