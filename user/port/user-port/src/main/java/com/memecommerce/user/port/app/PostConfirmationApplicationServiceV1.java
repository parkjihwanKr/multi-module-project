package com.memecommerce.user.port.app;

import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;

public interface PostConfirmationApplicationServiceV1 {
  void postConfirm(PostConfirmRequest request);
}
