package com.memecommerce.user.adapters.lambda.bootstrap;

import com.memecommerce.common.web.cognito.CognitoConstants;
import com.memecommerce.common.web.cognito.CognitoHttpClients;
import java.net.InetAddress;
import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class AuthWarmupBootstrap {

  private static final AtomicBoolean WARMED = new AtomicBoolean(false);

  private AuthWarmupBootstrap() {}

  public static void warmupIfNeeded() {
    String domain = System.getenv(CognitoConstants.COGNITO_DOMAIN);
    URI oidcConfig = isBlank(domain) ? null : CognitoHttpClients.wellKnownOidc(domain);
    URI tokenUri = isBlank(domain) ? null : CognitoHttpClients.tokenUri(domain);

    warmupIfNeeded(domain, oidcConfig, tokenUri);
  }

  public static void warmupIfNeeded(String domain, URI oidcConfig, URI tokenUri) {
    if (WARMED.get()) return;

    synchronized (AuthWarmupBootstrap.class) {
      if (WARMED.get()) return;

      try {
        // 1) OIDC discovery 예열
        if (oidcConfig != null) {
          CognitoHttpClients.warmupTouch(oidcConfig);
        }

        // 2) Token endpoint 예열
        if (tokenUri != null) {
          CognitoHttpClients.warmupTouch(tokenUri);
        }

        // 3) JWKS endpoint 예열
        URI jwks = jwksUri(domain);
        if (jwks != null) {
          CognitoHttpClients.warmupTouch(jwks);
        }

        // 4) DNS pre-resolve
        dnsWarmup(tokenUri);
        dnsWarmup(oidcConfig);
        dnsWarmup(jwks);

        WARMED.set(true);
        log.info(
            "[AuthWarmup] primed: domain={}, tokenUri={}, oidc={}, jwks={}",
            domain, tokenUri, oidcConfig, jwks);
      } catch (Throwable e) {
        log.warn("[AuthWarmup] priming failed: {}", e.toString());
      }
    }
  }

  private static URI jwksUri(String domain) {
    try {
      if (isBlank(domain)) return null;
      String base = CognitoHttpClients.normalizeDomain(domain);
      return URI.create(base + "/oauth2/jwks");
    } catch (Throwable ignore) {
      return null;
    }
  }

  private static void dnsWarmup(URI uri) {
    try {
      if (uri != null && uri.getHost() != null) {
        InetAddress.getByName(uri.getHost());
      }
    } catch (Throwable ignore) {}
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
