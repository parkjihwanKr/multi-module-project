package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.response.RefreshResponse;

public interface AuthRefreshApplicationServiceV1 {
  RefreshResponse refresh(String sessionId);
}
