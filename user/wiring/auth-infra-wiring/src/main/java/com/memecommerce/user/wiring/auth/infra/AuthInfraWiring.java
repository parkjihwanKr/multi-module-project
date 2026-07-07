package com.memecommerce.user.wiring.auth.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.env.EnvVars;
import com.memecommerce.user.auth.infra.env.EnvVarsLoader;
import com.memecommerce.user.auth.infra.env.SystemEnvProvider;
import java.net.http.HttpClient;
import java.time.Duration;

public class AuthInfraWiring {
  private AuthInfraWiring(){}
  private static volatile EnvProvider cachedEnvProvider;
  private static volatile EnvVars cachedEnvVars;
  private static volatile CognitoTokenClientImplV1 cachedCognitoTokenClient;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile HttpClient cachedHttpClient;
  public static EnvProvider envProvider(){
    EnvProvider local = cachedEnvProvider;
    if (local != null) return local;
    synchronized (AuthInfraWiring.class) {
      if (cachedEnvProvider == null) {
        cachedEnvProvider = new SystemEnvProvider();
      }
      return cachedEnvProvider;
    }
  }
  public static EnvVars envVarLoader(EnvProvider env){
    EnvVars local = cachedEnvVars;
    if (local != null) return local;
    synchronized (AuthInfraWiring.class) {
      if (cachedEnvVars == null) {
        cachedEnvVars = new EnvVarsLoader().load(env);
      }
      return cachedEnvVars;
    }
  }

  public static CognitoTokenClientImplV1 cognitoTokenClientImpl(){
    CognitoTokenClientImplV1 local = cachedCognitoTokenClient;
    if (local != null) return local;
    synchronized (AuthInfraWiring.class) {
      if (cachedCognitoTokenClient == null) {
        cachedCognitoTokenClient = new CognitoTokenClientImplV1(
            objectMapper(),
            httpClient()
        );
      }
      return cachedCognitoTokenClient;
    }
  }

  private static HttpClient httpClient() {
    HttpClient local = cachedHttpClient;
    if (local != null) return local;

    synchronized (AuthInfraWiring.class) {
      if (cachedHttpClient != null) return cachedHttpClient;
      cachedHttpClient = HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(3))
          .build();
      return cachedHttpClient;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (AuthInfraWiring.class) {
      if (cachedObjectMapper != null) return cachedObjectMapper;
      cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }
}
