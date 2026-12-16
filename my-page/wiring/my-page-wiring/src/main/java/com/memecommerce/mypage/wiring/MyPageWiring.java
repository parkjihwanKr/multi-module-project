package com.memecommerce.mypage.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.cart.wiring.export.CartExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.mypage.app.MyPageApplicationServiceImplV1;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MyPageWiring {
  private MyPageWiring(){}

  private static final LazyWiring<MyPageApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(MyPageWiring.class);

  public static MyPageApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = AwsDdbClients.ddbClient();
          return new MyPageApplicationServiceImplV1(
              UserExportWiring.useOutboundPort(dynamoDbClient),
              ProductExportWiring.queryOutboundPort(dynamoDbClient),
              EmojiExportWiring.queryOutboundPort(dynamoDbClient),
              MemeEmojiExportWiring.outboundPort(dynamoDbClient),
              CartExportWiring.queryOutboundPort(dynamoDbClient),
              PromotionExportWiring.outboundPort(dynamoDbClient),
              OrderExportWiring.outboundPort(dynamoDbClient));
        });
  }
}
