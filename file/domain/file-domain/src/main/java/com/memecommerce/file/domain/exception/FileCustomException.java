package com.memecommerce.file.domain.exception;

import com.memecommerce.common.exception.CustomException;

public class FileCustomException extends CustomException {
  public FileCustomException(FileExceptionCode e){
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public FileCustomException(FileExceptionCode e, String customMessage){
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }

  public FileCustomException(FileExceptionCode e, String fieldName, boolean useFieldName) {
    super(e.getHttpStatus(), e.getErrorCode(), fieldName + e.getMessage());
  }
}
