package com.memecommerce.mypage.wiring;

import com.memecommerce.cart.wiring.export.CartExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.mypage.app.MyPageApplicationServiceImplV1;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;

public class MyPageWiring {
  private MyPageWiring(){}
  private static volatile MyPageApplicationServiceV1 cachedApplicationService;

  public static MyPageApplicationServiceV1 applicationService() {
    if (cachedApplicationService != null) return cachedApplicationService;

    synchronized (MyPageWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MyPageApplicationServiceImplV1(
            UserExportWiring.useOutboundPort(),
            ProductExportWiring.queryOutboundPort(),
            EmojiExportWiring.queryOutboundPort(),
            MemeEmojiExportWiring.outboundPort(),
            CartExportWiring.queryOutboundPort(),
            PromotionExportWiring.outboundPort(),
            OrderExportWiring.outboundPort());
      }
      return cachedApplicationService;
    }
  }
}
