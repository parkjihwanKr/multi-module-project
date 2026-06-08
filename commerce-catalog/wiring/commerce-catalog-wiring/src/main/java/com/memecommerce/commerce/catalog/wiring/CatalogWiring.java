package com.memecommerce.commerce.catalog.wiring;

import com.memecommerce.commerce.catalog.app.CommerceCatalogApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;

public class CatalogWiring {
  private CatalogWiring(){}

  private static volatile CatalogPolicies cachedPolicies;
  private static volatile CommerceCatalogApplicationServiceV1 cachedApplicationService;

  public static CatalogPolicies policies() {
    CatalogPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedPolicies == null) cachedPolicies = new CatalogPolicies();
      return cachedPolicies;
    }
  }

  public static CommerceCatalogApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort) {
    CommerceCatalogApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new CommerceCatalogApplicationServiceImplV1(
                policies(),
                userQueryOutboundPort,
                productQueryOutboundPort,
                emojiQueryOutboundPort,
                memeEmojiQueryOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
