package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;

public interface PaymentQueryOutboundPortV1 {
  RefundPaymentSnapshot getRefundSnapshot(GetPaymentQuery query);
  PaymentSnapshot get(GetPaymentQuery query);
  PaymentSnapshot getByOrderId(String orderId);
}
