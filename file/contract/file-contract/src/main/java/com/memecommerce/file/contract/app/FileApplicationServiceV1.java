package com.memecommerce.file.contract.app;

import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.response.PresignResponse;

public interface FileApplicationServiceV1 {
  PresignResponse presign(PresignUploadsRequest request);
}
