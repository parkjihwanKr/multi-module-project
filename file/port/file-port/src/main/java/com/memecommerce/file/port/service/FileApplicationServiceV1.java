package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand;

public interface FileApplicationServiceV1 {
  PresignResult presign(PresignUploadsCommand command);
}
