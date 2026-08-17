package com.memecommerce.platform.aws.opensearch.client;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;

import java.time.Duration;

public final class OpenSearchClients {

  private static final Duration CONNECTION_TIMEOUT =
      Duration.ofSeconds(2);

  private static final Duration SOCKET_TIMEOUT =
      Duration.ofSeconds(5);

  private OpenSearchClients() {
  }

  public static OpenSearchClient create(
      String endpoint,
      String region
  ) {
    return create(endpoint, region, "es");
  }

  public static OpenSearchClient createServerless(
      String endpoint,
      String region
  ) {
    return create(endpoint, region, "aoss");
  }

  private static OpenSearchClient create(
      String endpoint,
      String region,
      String signingServiceName
  ) {

    return new OpenSearchClient(
        endpoint,
        Region.of(region),
        UrlConnectionHttpClient
            .builder()
            .connectionTimeout(
                CONNECTION_TIMEOUT
            )
            .socketTimeout(
                SOCKET_TIMEOUT
            )
            .build(),
        DefaultCredentialsProvider.create(),
        signingServiceName
    );
  }
}
