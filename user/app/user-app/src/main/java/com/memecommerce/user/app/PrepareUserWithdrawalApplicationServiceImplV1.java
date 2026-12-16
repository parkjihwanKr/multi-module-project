package com.memecommerce.user.app;

import com.memecommerce.user.contract.app.PrepareUserWithdrawalApplicationServiceV1;
import com.memecommerce.user.port.service.UserWithdrawalServiceV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PrepareUserWithdrawalApplicationServiceImplV1
    implements PrepareUserWithdrawalApplicationServiceV1 {
  private final Clock clock;
  private final UserWithdrawalServiceV1 service;

  @Override
  public void prepareExpiredWithdrawals() {
    service.prepareExpiredWithdrawals(Instant.now(clock));
  }
}
