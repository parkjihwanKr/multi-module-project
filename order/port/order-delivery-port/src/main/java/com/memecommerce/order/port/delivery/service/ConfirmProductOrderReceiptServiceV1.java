package com.memecommerce.order.port.delivery.service;

import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;

public interface ConfirmProductOrderReceiptServiceV1 {
  ConfirmProductOrderReceiptResult confirm(ConfirmProductOrderReceiptCommand command);
}
