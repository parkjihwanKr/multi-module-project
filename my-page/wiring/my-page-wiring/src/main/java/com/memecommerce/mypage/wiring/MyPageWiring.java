package com.memecommerce.mypage.wiring;

import com.memecommerce.cart.port.export.CartQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.mypage.app.MyPageApplicationServiceImplV1;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.PromotionQueryOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;

public class MyPageWiring {
  private MyPageWiring(){}
  private static volatile MyPageApplicationServiceV1 cachedApplicationService;

  public static MyPageApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      CartQueryOutboundPortV1 cartQueryOutboundPort,
      PromotionQueryOutboundPortV1 promotionQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort) {
    if (cachedApplicationService != null) return cachedApplicationService;

    synchronized (MyPageWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MyPageApplicationServiceImplV1(
            userQueryOutboundPort,
            productQueryOutboundPort,
            emojiQueryOutboundPort,
            memeEmojiQueryOutboundPort,
            cartQueryOutboundPort,
            promotionQueryOutboundPort,
            orderQueryOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
