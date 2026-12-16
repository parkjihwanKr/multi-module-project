package com.memecommerce.user.port.service;

import java.time.Instant;

public interface UserWithdrawalArchiveServiceV1 {
  void archiveReadyWithdrawals(Instant now);
}
