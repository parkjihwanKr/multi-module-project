package com.memecommerce.common.warmup.cognito;

import lombok.Getter;

public class CognitoCustomException extends RuntimeException{
  @Getter
  private final int status;
  @Getter
  private final String body;

  public CognitoCustomException(int status, String body){
    super("Cognito token request failed: " + status + " body=" + body);
    this.status = status;
    this.body = body;
  }
}
