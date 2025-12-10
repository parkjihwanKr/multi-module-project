package com.memecommerce.common.api.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CustomException extends RuntimeException {

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
