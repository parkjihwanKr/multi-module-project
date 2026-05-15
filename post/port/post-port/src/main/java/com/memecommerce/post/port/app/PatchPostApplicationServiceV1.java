package com.memecommerce.post.port.app;

import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import com.memecommerce.post.port.usecase.response.PatchPostResponse;

public interface PatchPostApplicationServiceV1 {
  PatchPostResponse patch(PatchPostRequest request);
}
