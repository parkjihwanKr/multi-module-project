package com.memecommerce.file.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class FileCustomException extends DomainException {
  private final FileExceptionCode code;
  public FileExceptionCode getCode(){
    return code;
  }
  public FileCustomException(FileExceptionCode code){
    super(code.getErrorCode(), code.getMessage());
    this.code = code;
  }

  public FileCustomException(FileExceptionCode code, String customMessage){
    super(code.getErrorCode(), customMessage);
    this.code = code;
  }
}
