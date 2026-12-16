package com.memecommerce.platform.aws.sns;

import java.time.Duration;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;

public final class SnsClients {
  private SnsClients() {}
  private static final class Holder {
    private static final SnsClient CLIENT = SnsClient.builder()
        .httpClientBuilder(UrlConnectionHttpClient.builder()
            .connectionTimeout(Duration.ofMillis(300)).socketTimeout(Duration.ofSeconds(2)))
        .overrideConfiguration(ClientOverrideConfiguration.builder()
            .apiCallAttemptTimeout(Duration.ofSeconds(3)).apiCallTimeout(Duration.ofSeconds(8)).build())
        .build();
  }
  public static SnsClient sns() { return Holder.CLIENT; }
}
