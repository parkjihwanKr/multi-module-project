package com.memecommerce.promotion.wiring.query;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.promotion.app.query.GetPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionQueryWiring {
  private PromotionQueryWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile GetPromotionApplicationServiceV1 cachedApplicationService;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static GetPromotionApplicationServiceV1 applicationService(){
    GetPromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PromotionQueryWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new GetPromotionApplicationServiceImplV1(
            PromotionQueryExportWiring.queryService(dynamoDbClient),
            new GetPromotionPolicyImplV1(clock()),
            UserExportWiring.useOutboundPort(dynamoDbClient),
            CommerceMetricExportWiring.commandOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (PromotionQueryWiring.class) {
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
