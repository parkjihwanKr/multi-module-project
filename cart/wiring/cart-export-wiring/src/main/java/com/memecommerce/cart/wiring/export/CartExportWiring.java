package com.memecommerce.cart.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.cart.infra.export.repository.CartDdbAdapterV1;
import com.memecommerce.cart.infra.export.service.CartQueryOutboundPortImplV1;
import com.memecommerce.cart.infra.export.validator.CartOutboundValidator;
import com.memecommerce.cart.port.export.service.CartQueryOutboundPortV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CartExportWiring {
  private CartExportWiring(){}
  private static final String CARTS_TABLE =
      Optional.ofNullable(System.getenv("CARTS_TABLE"))
          .orElse("memeowhub-carts");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CartQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile CartDdbAdapterV1 cachedAdapter;
  private static volatile CartOutboundValidator cartValidator;

  public static CartQueryOutboundPortV1 queryOutboundPort() {
    CartQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (CartExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new CartQueryOutboundPortImplV1(adapter(ddbClient()));
      }
      return cachedQueryOutboundPort;
    }
  }

  public static CartQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new CartQueryOutboundPortImplV1(adapter(dynamoDbClient));
  }


  private static CartDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    CartDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (CartExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new CartDdbAdapterV1(dynamoDbClient, CARTS_TABLE, validator());
      }
      return cachedAdapter;
    }
  }

  private static CartOutboundValidator validator() {
    CartOutboundValidator local = cartValidator;
    if (local != null) return local;

    synchronized (CartExportWiring.class) {
      if (cartValidator == null) {
        cartValidator = new CartOutboundValidator();
      }
      return cartValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) return local;

    synchronized (CartExportWiring.class) {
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
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }
}
