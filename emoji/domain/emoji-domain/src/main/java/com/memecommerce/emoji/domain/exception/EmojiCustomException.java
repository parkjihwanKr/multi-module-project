package com.memecommerce.emoji.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class EmojiCustomException extends DomainException {

  public EmojiCustomException(EmojiExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public EmojiCustomException(EmojiExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}
