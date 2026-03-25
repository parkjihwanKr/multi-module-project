package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.usecase.query.UpdatePaymentQuery;

public interface PaymentQueryOutboundPortV1 {
  RefundPaymentSnapshot find(GetPaymentQuery query);
  PaymentSnapshot updateRefund(UpdatePaymentQuery query);
}
