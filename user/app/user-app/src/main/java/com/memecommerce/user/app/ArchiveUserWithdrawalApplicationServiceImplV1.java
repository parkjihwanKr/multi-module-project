package com.memecommerce.user.app;

import com.memecommerce.user.contract.app.ArchiveUserWithdrawalApplicationServiceV1;
import com.memecommerce.user.port.service.UserWithdrawalArchiveServiceV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ArchiveUserWithdrawalApplicationServiceImplV1
    implements ArchiveUserWithdrawalApplicationServiceV1 {
  private final Clock clock;
  private final UserWithdrawalArchiveServiceV1 service;

  @Override
  public void archiveReadyWithdrawals() {
    service.archiveReadyWithdrawals(Instant.now(clock));
  }
}
