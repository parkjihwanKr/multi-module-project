package com.memecommerce.cart.port.export.service;

import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import java.util.List;

public interface CartOutboundPortV1 {
  List<CartSnapshot> getSnapshot(GetCartQuery query);
  int getMyCartTotalCount(String sub);

  /** 주문 결제가 확정된 장바구니 항목을 완료 상태로 전환한다. */
  void confirmPayment(ConfirmCartPaymentCommand command);

}
