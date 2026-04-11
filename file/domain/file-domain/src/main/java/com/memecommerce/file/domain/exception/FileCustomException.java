package com.memecommerce.file.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;
import lombok.Getter;

@Getter
public class FileCustomException extends DomainException {
  private final FileExceptionCode code;

  public FileCustomException(FileExceptionCode code){
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public FileCustomException(FileExceptionCode code, String customMessage){
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }
}
