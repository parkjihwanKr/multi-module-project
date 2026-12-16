package com.memecommerce.emoji.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class EmojiCustomException extends BusinessException {

  public EmojiCustomException(EmojiExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public EmojiCustomException(EmojiExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }

  public EmojiCustomException(EmojiExceptionCode ex, Throwable cause) {
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
    initCause(cause);
  }
}

