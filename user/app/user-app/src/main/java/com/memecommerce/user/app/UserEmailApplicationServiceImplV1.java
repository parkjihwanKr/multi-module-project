package com.memecommerce.user.app;

import com.memecommerce.user.port.usecase.command.UpdateVerifiedUserEmailCommand;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
import com.memecommerce.user.contract.usecase.request.ChangeUserEmailRequest;
import com.memecommerce.user.contract.usecase.response.UserEmailResponse;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.auth.refresh.service.AuthRefreshServiceV1;
import com.memecommerce.user.port.auth.refresh.usecase.command.RefreshTokenCommand;
import com.memecommerce.user.port.auth.refresh.usecase.status.AuthProcessStatus;
import com.memecommerce.user.port.cognito.service.UserEmailIdentityPortV1;
import com.memecommerce.user.port.repository.UserEmailRepositoryV1;
import java.time.Clock;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class UserEmailApplicationServiceImplV1 implements UserEmailApplicationServiceV1 {
  private final SessionQueryOutboundPortV1 sessions;
  private final SessionCommandOutboundPortV1 sessionCommands;
  private final AuthRefreshServiceV1 tokens;
  private final UserEmailIdentityPortV1 identity;
  private final UserEmailRepositoryV1 repository;
  private final Clock clock;

  @Override
  public UserEmailResponse change(ChangeUserEmailRequest request) {
    String destination = identity.change(accessToken(request), request.getEmail());
    return UserEmailResponse.of("VERIFICATION_REQUIRED", destination);
  }

  @Override
  public UserEmailResponse resend(ChangeUserEmailRequest request) {
    return UserEmailResponse.of("VERIFICATION_REQUIRED", identity.resend(accessToken(request)));
  }

  @Override
  public UserEmailResponse verify(ChangeUserEmailRequest request) {
    // 1) Cognito가 확인한 이메일만 회원 DB에 반영한다.
    String token = accessToken(request);
    var before = tokens.findBySub(request.getSub());
    String email = identity.verify(token, request.getEmail(), request.getCode());
    repository.updateVerifiedEmail(UpdateVerifiedUserEmailCommand.of(
        request.getSub(), email, before.getVer() == null ? 0L : before.getVer()));
    return UserEmailResponse.of("VERIFIED", email);
  }

  private String accessToken(ChangeUserEmailRequest request) {
    // 2) 세션 소유자와 만료를 검증하고 서버에서 토큰을 갱신한다.
    var query = GetSessionQuery.of(request.getSessionId(), "WEB_PREFIX");
    var session = sessions.findById(query);
    long ttl = Duration.between(clock.instant(), session.getExpiresAt()).getSeconds();
    if (!request.getSub().equals(session.getUserSub()) || ttl <= 0)
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    var result = tokens.refresh(RefreshTokenCommand.of(request.getSessionId(), "WEB_PREFIX", session.getRefreshToken()));
    if (result.getStatus() != AuthProcessStatus.SUCCESS)
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    if (!request.getSub().equals(tokens.extractSub(result.getIdToken())))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    ttl = Duration.between(clock.instant(), session.getExpiresAt()).getSeconds();
    if (ttl <= 0) throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    var user = tokens.findBySub(request.getSub());
    // 3) 회전된 refresh token을 저장하되 기존 세션 만료 시각을 연장하지 않는다.
    sessionCommands.upsert(UpsertSessionCommand.builder().sessionId(request.getSessionId())
        .sessionType("WEB_PREFIX").userSub(request.getSub()).refreshToken(result.getRefreshToken())
        .role(user.getRole().getAuthority()).pubId(user.getPubId()).nickname(user.getNickname())
        .refreshTtl(ttl).build());
    identity.requireSubject(result.getAccessToken(), request.getSub());
    return result.getAccessToken();
  }
}
