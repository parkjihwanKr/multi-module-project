package com.memecommerce.emoji.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class EmojiCustomException extends DomainException {

  public EmojiCustomException(EmojiExceptionCode ex){
    super(ex.getCode(), ex.getMessage());
  }

  public EmojiCustomException(EmojiExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage);
  }
}
