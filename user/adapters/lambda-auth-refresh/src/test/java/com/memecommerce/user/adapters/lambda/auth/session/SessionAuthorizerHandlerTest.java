package com.memecommerce.user.adapters.lambda.auth.session;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2CustomAuthorizerEvent;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SessionAuthorizerHandlerTest {
  private final SessionQueryOutboundPortV1 sessions = mock(SessionQueryOutboundPortV1.class);
  private final Instant now = Instant.parse("2026-11-02T00:00:00Z");
  private final SessionAuthorizerHandler handler = new SessionAuthorizerHandler(sessions, Clock.fixed(now, ZoneOffset.UTC));

  private APIGatewayV2CustomAuthorizerEvent event() {
    var event = new APIGatewayV2CustomAuthorizerEvent();
    event.setHeaders(Map.of("cookie", "__Host-sessionId=test-session"));
    return event;
  }

  private SessionAuthorizationSnapshot snapshot(Instant expiresAt) {
    return SessionAuthorizationSnapshot.builder().sub("buyer").role("USER").pubId("public-id")
        .nickname("buyer").sessionType("WEB_PREFIX").expiresAt(expiresAt).build();
  }

  @Test void authorizesValidSession() {
    when(sessions.findAuthorizationById(any())).thenReturn(snapshot(now.plusSeconds(60)));
    var result = handler.handleRequest(event(), null);
    assertTrue(result.getIsAuthorized());
    assertEquals("buyer", result.getContext().get("sub"));
    verify(sessions, times(1)).findAuthorizationById(any());
  }

  @Test void missingCookieDoesNotQueryDatabase() {
    assertFalse(handler.handleRequest(new APIGatewayV2CustomAuthorizerEvent(), null).getIsAuthorized());
    verifyNoInteractions(sessions);
  }

  @Test void expiredOrAbsentSessionIsDenied() {
    when(sessions.findAuthorizationById(any())).thenReturn(snapshot(now));
    assertFalse(handler.handleRequest(event(), null).getIsAuthorized());
    when(sessions.findAuthorizationById(any())).thenThrow(new SessionCustomException(SessionExceptionCode.NOT_FOUND));
    assertFalse(handler.handleRequest(event(), null).getIsAuthorized());
  }

  @Test void databaseFailurePropagatesAsAuthorizerErrorWithoutAllowingRequest() {
    var failure = new SessionCustomException(SessionExceptionCode.DYNAMODB_OPERATION_FAILED);
    when(sessions.findAuthorizationById(any())).thenThrow(failure);
    var error = assertThrows(IllegalStateException.class, () -> handler.handleRequest(event(), null));
    assertSame(failure, error.getCause());
    verify(sessions, times(1)).findAuthorizationById(any());
  }

  @Test void corruptSessionAndUnexpectedFailureAreNotAuthenticationDenials() {
    when(sessions.findAuthorizationById(any())).thenThrow(
        new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, "expiresAt"));
    assertThrows(IllegalStateException.class, () -> handler.handleRequest(event(), null));
    doThrow(new IllegalStateException("unexpected")).when(sessions).findAuthorizationById(any());
    assertThrows(IllegalStateException.class, () -> handler.handleRequest(event(), null));
  }
}
