package com.memecommerce.user.adapters.lambda.auth.session;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2CustomAuthorizerEvent;
import com.amazonaws.services.lambda.runtime.events.SimpleIAMPolicyResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.CookieUtils;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import com.memecommerce.session.wiring.SessionWiring;
import java.time.Clock;
import java.util.Map;
import java.util.logging.Logger;

public final class SessionAuthorizerHandler
    implements RequestHandler<APIGatewayV2CustomAuthorizerEvent, SimpleIAMPolicyResponse> {

  private static final Logger LOG = Logger.getLogger(SessionAuthorizerHandler.class.getName());
  private static final String SESSION_ID_COOKIE = "__Host-sessionId";
  private static final String WEB_SESSION_TYPE = "WEB_PREFIX";

  private final SessionQueryOutboundPortV1 sessionQueryOutboundPort;
  private final Clock clock;

  public SessionAuthorizerHandler() {
    this(SessionWiring.sessionAuthorizerQueryOutboundPort(), Clock.systemUTC());
  }

  SessionAuthorizerHandler(SessionQueryOutboundPortV1 sessionQueryOutboundPort, Clock clock) {
    this.sessionQueryOutboundPort = sessionQueryOutboundPort;
    this.clock = clock;
  }

  @Override
  public SimpleIAMPolicyResponse handleRequest(
      APIGatewayV2CustomAuthorizerEvent event, Context context) {
    try {
      String sessionId = extractSessionId(event);
      if (sessionId == null) {
        return deny();
      }

      SessionAuthorizationSnapshot session;
      long started = System.nanoTime();
      try {
        session = sessionQueryOutboundPort.findAuthorizationById(
            GetSessionQuery.of(sessionId, WEB_SESSION_TYPE));
      } finally {
        LOG.info("event=session_authorization_lookup requestId="
            + (event.getRequestContext() == null ? "-" : event.getRequestContext().getRequestId())
            + " elapsedMs=" + (System.nanoTime() - started) / 1_000_000);
      }
      if (session == null) throw new IllegalStateException("Session authorization snapshot is missing");
      if (!session.getExpiresAt().isAfter(clock.instant())) return deny();
      return SimpleIAMPolicyResponse.builder()
          .withIsAuthorized(true)
          .withContext(
              Map.of(
                  "sub", session.getSub(),
                  "role", session.getRole(),
                  "pubId", session.getPubId(),
                  "nickname", session.getNickname()))
          .build();
    } catch (BusinessException exception) {
      if (exception.getStatus() < 500) return deny();
      LOG.severe("event=session_authorizer_unavailable code=" + exception.getErrorCode());
      throw new IllegalStateException("Session authorization unavailable", exception);
    } catch (RuntimeException exception) {
      LOG.severe("event=session_authorizer_unavailable code=UNEXPECTED_FAILURE");
      throw new IllegalStateException("Session authorization unavailable", exception);
    }
  }

  private static String extractSessionId(APIGatewayV2CustomAuthorizerEvent event) {
    if (event == null) {
      return null;
    }
    String sessionId = CookieUtils.getCookie(event.getCookies(), SESSION_ID_COOKIE);
    if (sessionId == null || sessionId.isBlank()) {
      sessionId = CookieUtils.extractCookie(event.getHeaders(), SESSION_ID_COOKIE);
    }
    return sessionId == null || sessionId.isBlank() ? null : sessionId;
  }

  private static SimpleIAMPolicyResponse deny() {
    return SimpleIAMPolicyResponse.builder().withIsAuthorized(false).withContext(Map.of()).build();
  }
}
