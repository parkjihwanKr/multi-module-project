package com.memecommerce.user.adapters.lambda.bootstrap;

import com.memecommerce.common.web.cognito.CognitoHttpClients;
import java.net.InetAddress;
import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class AuthCallbackBootstrap {

  private static final AtomicBoolean WARMED = new AtomicBoolean(false);

  private AuthCallbackBootstrap() {}

  /**
   * AuthCallbackHandler cold-start priming.
   * - 실패해도 기능 장애가 아니므로 예외는 삼킨다.
   */
  public static void warmupIfNeeded(
      String domain, URI oidcConfig, URI tokenUri) {

    if (WARMED.get()) return;

    synchronized (AuthCallbackBootstrap.class) {
      if (WARMED.get()) return;

      try {
        // 1) Core warmup (Jackson, SSL, etc)
        // WarmupCore.base();

        // 2) OIDC discovery
        if (oidcConfig != null) {
          CognitoHttpClients.warmupTouch(oidcConfig);
        }

        // 3) Token endpoint
        if (tokenUri != null) {
          CognitoHttpClients.warmupTouch(tokenUri);
        }

        // 4) JWKS (Hosted UI 커스텀 도메인 기준)
        try {
          if (domain != null && !domain.isBlank()) {
            String base = domain.endsWith("/")
                ? domain.substring(0, domain.length() - 1)
                : domain;

            URI jwks = URI.create(base + "/oauth2/jwks");
            // WarmupHttp.touch(jwks);
          }
        } catch (Throwable ignore) {}

        // 5) DNS pre-resolve
        dnsWarmup(tokenUri);
        dnsWarmup(oidcConfig);
        dnsWarmupDomain(domain);

        WARMED.set(true);

        log.info(
            "[AuthCallbackWarmup] primed: domain={}, tokenUri={}, oidc={}",
            domain, tokenUri, oidcConfig);

      } catch (Throwable e) {
        log.warn("[AuthCallbackWarmup] priming failed: {}", e.toString());
      }
    }
  }

  private static void dnsWarmup(URI uri) {
    try {
      if (uri != null && uri.getHost() != null) {
        InetAddress.getByName(uri.getHost());
      }
    } catch (Throwable ignore) {}
  }

  private static void dnsWarmupDomain(String domain) {
    try {
      if (domain == null || domain.isBlank()) return;

      var d = URI.create(domain);
      if (d.getHost() != null) {
        InetAddress.getByName(d.getHost());
      }
    } catch (Throwable ignore) {}
  }
}