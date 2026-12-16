package com.memecommerce.cart.infra.export.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.infra.export.repository.CartDdbAdapterV1;
import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartOutboundPortImplV1 implements CartOutboundPortV1 {

  private final CartDdbAdapterV1 adapter;

  @Override
  public List<CartSnapshot> getSnapshot(GetCartQuery query) {
    List<Cart> carts = adapter.findAll(query);
    return CartSnapshot.listOf(carts);
  }

  @Override
  public int getMyCartTotalCount(String sub) {
    return adapter.getMyCartTotalCount(sub);
  }

  @Override
  public void confirmPayment(ConfirmCartPaymentCommand command) {
    adapter.confirmPayment(command);
  }
}
