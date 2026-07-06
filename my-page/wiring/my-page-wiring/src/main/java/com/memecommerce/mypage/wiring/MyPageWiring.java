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
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MyPageWiring {
  private MyPageWiring(){}
  private static volatile MyPageApplicationServiceV1 cachedApplicationService;

  public static MyPageApplicationServiceV1 applicationService() {
    if (cachedApplicationService != null) return cachedApplicationService;

    synchronized (MyPageWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new MyPageApplicationServiceImplV1(
            UserExportWiring.useOutboundPort(dynamoDbClient),
            ProductExportWiring.queryOutboundPort(dynamoDbClient),
            EmojiExportWiring.queryOutboundPort(dynamoDbClient),
            MemeEmojiExportWiring.outboundPort(dynamoDbClient),
            CartExportWiring.queryOutboundPort(dynamoDbClient),
            PromotionExportWiring.outboundPort(dynamoDbClient),
            OrderExportWiring.outboundPort(dynamoDbClient));
      }
      return cachedApplicationService;
    }
  }

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (MyPageWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
}
