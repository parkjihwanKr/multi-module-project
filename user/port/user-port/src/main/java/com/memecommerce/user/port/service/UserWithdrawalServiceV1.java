package com.memecommerce.user.port.service;

import java.time.Instant;

public interface UserWithdrawalServiceV1 {
  void prepareExpiredWithdrawals(Instant now);
}
