package com.memecommerce.platform.aws.vector;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3vectors.S3VectorsClient;

public final class VectorClients {
  private VectorClients() {}
  private static ClientOverrideConfiguration configuration() {
    return ClientOverrideConfiguration.builder()
        .apiCallTimeout(Duration.ofSeconds(15))
        .build();
  }

  public static S3VectorsClient vectors(Region region) {
    return S3VectorsClient.builder()
        .region(region)
        .httpClientBuilder(
            UrlConnectionHttpClient.builder())
        .overrideConfiguration(configuration())
        .build();
  }

  public static S3Client documents(Region region) {
    return S3Client.builder()
        .region(region)
        .httpClientBuilder(UrlConnectionHttpClient.builder())
        .overrideConfiguration(configuration())
        .build();
  }
}

