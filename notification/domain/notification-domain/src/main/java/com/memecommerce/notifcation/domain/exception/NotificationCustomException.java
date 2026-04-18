package com.memecommerce.notifcation.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;
import lombok.Getter;

@Getter
public class NotificationCustomException extends DomainException {

  public NotificationCustomException(NotificationExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public NotificationCustomException(NotificationExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}
