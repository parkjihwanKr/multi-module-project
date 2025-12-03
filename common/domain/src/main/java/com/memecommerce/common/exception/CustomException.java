package com.memecommerce.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CustomException extends RuntimeException {

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
