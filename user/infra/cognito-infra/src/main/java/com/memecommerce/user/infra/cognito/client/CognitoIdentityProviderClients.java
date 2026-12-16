package com.memecommerce.user.infra.cognito.client;

import java.time.Duration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

/**
 * CognitoIdentityProviderClient 생성 전용 Factory.
 *
 * <p>PostConfirmation 이후 Cognito custom attributes 갱신에 사용한다.
 */
public final class CognitoIdentityProviderClients {

  private static final String ENV_AWS_REGION = "AWS_REGION";
  private static final String DEFAULT_REGION = "ap-northeast-2";

  private CognitoIdentityProviderClients() {
  }

  public static CognitoIdentityProviderClient create() {
    return create(resolveRegion());
  }

  public static CognitoIdentityProviderClient create(String region) {
    return create(Region.of(requireText(region, "region must not be blank")));
  }

  public static CognitoIdentityProviderClient create(Region region) {
    return CognitoIdentityProviderClient.builder()
        .region(region)
        .httpClientBuilder(UrlConnectionHttpClient.builder())
        .credentialsProvider(DefaultCredentialsProvider.create())
        .overrideConfiguration(ClientOverrideConfiguration.builder()
            .apiCallTimeout(Duration.ofSeconds(5))
            .apiCallAttemptTimeout(Duration.ofSeconds(2))
            // .retryStrategy(RetryMode.STANDARD)
            .build())
        .build();
  }

  private static Region resolveRegion() {
    String region = System.getenv(ENV_AWS_REGION);
    if (region == null || region.isBlank()) {
      region = DEFAULT_REGION;
    }

    return Region.of(region);
  }

  private static String requireText(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(message);
    }

    return value.trim();
  }
}
