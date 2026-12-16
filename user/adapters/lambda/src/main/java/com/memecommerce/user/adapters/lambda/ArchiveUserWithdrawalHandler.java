package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.user.wiring.UserWithdrawalWiring;
import java.util.Map;

public final class ArchiveUserWithdrawalHandler implements RequestHandler<Map<String, Object>, Void> {
  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    UserWithdrawalWiring.archiveApplicationService().archiveReadyWithdrawals();
    return null;
  }
}
