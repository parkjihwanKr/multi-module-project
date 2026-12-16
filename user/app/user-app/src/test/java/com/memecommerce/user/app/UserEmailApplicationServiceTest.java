package com.memecommerce.user.app;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.memecommerce.session.port.export.*;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import com.memecommerce.user.contract.usecase.request.ChangeUserEmailRequest;
import com.memecommerce.user.domain.entity.*;
import com.memecommerce.user.domain.exception.*;
import com.memecommerce.user.port.auth.refresh.service.AuthRefreshServiceV1;
import com.memecommerce.user.port.auth.refresh.usecase.result.RefreshTokenResult;
import com.memecommerce.user.port.cognito.service.UserEmailIdentityPortV1;
import com.memecommerce.user.port.repository.UserEmailRepositoryV1;
import java.time.*;
import org.junit.jupiter.api.Test;
class UserEmailApplicationServiceTest {
  final Instant now = Instant.parse("2026-10-03T00:00:00Z");
  final SessionQueryOutboundPortV1 sessions = mock(SessionQueryOutboundPortV1.class);
  final SessionCommandOutboundPortV1 commands = mock(SessionCommandOutboundPortV1.class);
  final AuthRefreshServiceV1 tokens = mock(AuthRefreshServiceV1.class);
  final UserEmailIdentityPortV1 identity = mock(UserEmailIdentityPortV1.class);
  final UserEmailRepositoryV1 repository = mock(UserEmailRepositoryV1.class);
  final UserEmailApplicationServiceImplV1 service = new UserEmailApplicationServiceImplV1(sessions, commands, tokens, identity, repository, Clock.fixed(now, ZoneOffset.UTC));
  void authenticated(String sub, Instant expiry) {
    when(sessions.findById(any())).thenReturn(SessionSnapshot.builder().userSub(sub).expiresAt(expiry).refreshToken("refresh").build());
    when(tokens.refresh(any())).thenReturn(RefreshTokenResult.success("id", "access", "rotated", 3600, ""));
    when(tokens.extractSub("id")).thenReturn("user");
    when(tokens.findBySub("user")).thenReturn(User.builder().sub("user").role(Role.USER).pubId("public").nickname("member").ver(2L).build());
  }
  @Test void changeDoesNotWriteUnverifiedEmail() {
    authenticated("user", now.plusSeconds(3600));
    when(identity.change("access", "new@example.com")).thenReturn("n***@example.com");
    assertEquals("VERIFICATION_REQUIRED", service.change(ChangeUserEmailRequest.change("user", "session", "new@example.com")).getStatus());
    verifyNoInteractions(repository);
    verify(commands).upsert(argThat(c -> c.getRefreshTtl() == 3600 && "rotated".equals(c.getRefreshToken())));
  }
  @Test void verifiedEmailUsesVersionAndActualCognitoAddress() {
    authenticated("user", now.plusSeconds(3600));
    when(identity.verify("access", "new@example.com", "123456")).thenReturn("new@example.com");
    service.verify(ChangeUserEmailRequest.verify("user", "session", "new@example.com", "123456"));
    verify(repository).updateVerifiedEmail(argThat(c -> c.getExpectedVer() == 2 && "new@example.com".equals(c.getEmail())));
  }
  @Test void invalidCodeDoesNotWriteEmail() {
    authenticated("user", now.plusSeconds(3600));
    when(identity.verify(anyString(), anyString(), anyString())).thenThrow(new UserCustomException(UserExceptionCode.EMAIL_CODE_INVALID));
    assertThrows(UserCustomException.class, () -> service.verify(ChangeUserEmailRequest.verify("user", "session", "new@example.com", "123456")));
    verifyNoInteractions(repository);
  }
  @Test void anotherUsersSessionIsRejectedBeforeRefresh() {
    authenticated("other", now.plusSeconds(3600));
    assertThrows(UserCustomException.class, () -> service.resend(ChangeUserEmailRequest.resend("user", "session")));
    verify(tokens, never()).refresh(any());
    verifyNoInteractions(identity, repository, commands);
  }
  @Test void expiredSessionIsRejectedBeforeRefresh() {
    authenticated("user", now);
    assertThrows(UserCustomException.class, () -> service.resend(ChangeUserEmailRequest.resend("user", "session")));
    verify(tokens, never()).refresh(any());
  }
}
