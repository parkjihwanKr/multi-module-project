package com.memecommerce.post.port.app;

import com.memecommerce.post.port.usecase.request.SoftDeleteOrRestorePostRequest;

public interface SoftDeleteOrRestorePostApplicationServiceV1 {
  void softDeleteOrRestore(SoftDeleteOrRestorePostRequest request);
}
