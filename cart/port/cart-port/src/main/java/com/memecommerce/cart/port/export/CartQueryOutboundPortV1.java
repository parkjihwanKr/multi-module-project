package com.memecommerce.cart.port.export;

import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import java.util.List;

public interface CartQueryOutboundPortV1 {
  List<CartSnapshot> getSnapshot(GetCartQuery query);
  int getMyCartTotalCount(String sub);

}
