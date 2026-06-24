package com.memecommerce.order.app.policy.checkout;

import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import com.memecommerce.order.port.usecase.checkout.CheckoutRecipient;
import com.memecommerce.order.port.usecase.checkout.request.CreateOrderFromCartRequest;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.List;

public interface OrderCheckoutPolicyV1 {
  CheckoutRecipient validateCheckout(
      CreateOrderFromCartRequest request,
      UserSnapshot userSnapshot,
      List<CartSnapshot> cartSnapshots);
}
