package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;

public interface PostConfirmationApplicationServiceV1 {
  void postConfirm(PostConfirmRequest request);
}
