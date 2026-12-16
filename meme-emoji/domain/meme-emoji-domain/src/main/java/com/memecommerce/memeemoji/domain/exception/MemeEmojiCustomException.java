package com.memecommerce.memeemoji.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class MemeEmojiCustomException extends BusinessException {

  public MemeEmojiCustomException(MemeEmojiExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public MemeEmojiCustomException(MemeEmojiExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }

  public MemeEmojiCustomException(
      MemeEmojiExceptionCode ex, String customMessage, Throwable cause) {
    super(ex.getCode(), customMessage, ex.getStatus());
    initCause(cause);
  }
}

