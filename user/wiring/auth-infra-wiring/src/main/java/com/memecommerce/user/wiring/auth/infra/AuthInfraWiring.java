package com.memecommerce.user.wiring.auth.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.env.EnvVars;
import com.memecommerce.user.auth.infra.env.EnvVarsLoader;
import com.memecommerce.user.auth.infra.env.SystemEnvProvider;
import com.memecommerce.platform.wiring.LazyWiring;
import java.net.http.HttpClient;
import java.time.Duration;

public class AuthInfraWiring {
  private AuthInfraWiring(){}

  private static final LazyWiring<EnvProvider> cachedEnvProvider =
      new LazyWiring<>(AuthInfraWiring.class);
  private static final LazyWiring<EnvVars> cachedEnvVars = new LazyWiring<>(AuthInfraWiring.class);
  private static final LazyWiring<CognitoTokenClientImplV1> cachedCognitoTokenClient =
      new LazyWiring<>(AuthInfraWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(AuthInfraWiring.class);
  private static final LazyWiring<HttpClient> cachedHttpClient =
      new LazyWiring<>(AuthInfraWiring.class);

  public static EnvProvider envProvider() {
    return cachedEnvProvider.get(() -> new SystemEnvProvider());
  }

  public static EnvVars envVarLoader(EnvProvider env) {
    return cachedEnvVars.get(() -> new EnvVarsLoader().load(env));
  }

  public static CognitoTokenClientImplV1 cognitoTokenClientImpl() {
    return cachedCognitoTokenClient.get(
        () -> new CognitoTokenClientImplV1(objectMapper(), httpClient()));
  }

  private static HttpClient httpClient() {
    return cachedHttpClient.get(
        () -> HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.externalApiMapper());
  }
}
