package com.memecommerce.cart.port.export.service;

import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import java.util.List;

public interface CartQueryOutboundPortV1 {
  List<CartSnapshot> getSnapshot(GetCartQuery query);
  int getMyCartTotalCount(String sub);

}
