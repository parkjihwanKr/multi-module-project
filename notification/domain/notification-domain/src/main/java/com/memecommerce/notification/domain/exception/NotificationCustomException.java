package com.memecommerce.notification.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;
import lombok.Getter;

@Getter
public class NotificationCustomException extends BusinessException {

  public NotificationCustomException(NotificationExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public NotificationCustomException(NotificationExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}

