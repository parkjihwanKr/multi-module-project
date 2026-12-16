package com.memecommerce.platform.aws.bedrock;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockagentruntime.BedrockAgentRuntimeClient;
import software.amazon.awssdk.services.bedrockagent.BedrockAgentClient;

public final class BedrockClients {
  private BedrockClients() {}
  private static ClientOverrideConfiguration configuration() {
    return ClientOverrideConfiguration.builder().apiCallTimeout(Duration.ofSeconds(24))
        .apiCallAttemptTimeout(Duration.ofSeconds(20)).build();
  }
  public static BedrockRuntimeClient runtime(Region region) {
    return BedrockRuntimeClient.builder().region(region).httpClientBuilder(UrlConnectionHttpClient.builder())
        .overrideConfiguration(configuration()).build();
  }
  public static BedrockAgentRuntimeClient knowledgeRuntime(Region region) {
    return BedrockAgentRuntimeClient.builder().region(region).httpClientBuilder(UrlConnectionHttpClient.builder())
        .overrideConfiguration(configuration()).build();
  }
  public static BedrockAgentClient agent(Region region) {
    return BedrockAgentClient.builder().region(region).httpClientBuilder(UrlConnectionHttpClient.builder())
        .overrideConfiguration(configuration()).build();
  }
}

