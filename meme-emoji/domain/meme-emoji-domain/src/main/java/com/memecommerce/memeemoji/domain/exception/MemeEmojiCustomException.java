package com.memecommerce.memeemoji.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class MemeEmojiCustomException extends DomainException {

  public MemeEmojiCustomException(MemeEmojiExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public MemeEmojiCustomException(MemeEmojiExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}
