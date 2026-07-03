package com.memecommerce.order.app.create.policy;

import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.port.create.usecase.command.CheckoutRecipient;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.List;

public interface CheckoutOrderPolicyV1 {
  CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest request,
      UserSnapshot userSnapshot,
      List<CartSnapshot> cartSnapshots);
}
