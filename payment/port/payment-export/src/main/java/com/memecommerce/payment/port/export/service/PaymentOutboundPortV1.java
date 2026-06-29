package com.memecommerce.payment.port.export.service;

import com.memecommerce.payment.port.export.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.export.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import com.memecommerce.payment.port.export.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.export.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.export.usecase.query.GetPaymentQuery;

public interface PaymentOutboundPortV1 {
  RefundPaymentSnapshot getRefundSnapshot(GetPaymentQuery query);
  PaymentSnapshot getById(String id);
  PaymentSnapshot updateRefund(UpdateRefundPaymentCommand command);
  PaymentSnapshot requestRefund(RequestRefundPaymentCommand command);
  //  PaymentSnapshot createTarget(CreateTargetPaymentCommand command);
//  PaymentSnapshot confirmSync(ConfirmPaymentCommand command);
  PaymentSnapshot refundTarget(RefundTargetPaymentCommand command);
//  PaymentSnapshot refund(RefundPaymentCommand command);
}
