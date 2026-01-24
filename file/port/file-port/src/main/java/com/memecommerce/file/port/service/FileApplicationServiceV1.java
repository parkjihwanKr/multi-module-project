package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.PresignResult;
import com.memecommerce.file.port.usecase.PresignUploadsCommand;

public interface FileApplicationServiceV1 {
  PresignResult presign(PresignUploadsCommand command);
}
