package com.memecommerce.user.port.auth.refresh.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.auth.refresh.usecase.command.RefreshTokenCommand;
import com.memecommerce.user.port.auth.refresh.usecase.result.RefreshTokenResult;

public interface AuthRefreshServiceV1 {
  RefreshTokenResult refresh(RefreshTokenCommand command);
  String extractSub(String sub);
  User findBySub(String newTokenSub);
}
