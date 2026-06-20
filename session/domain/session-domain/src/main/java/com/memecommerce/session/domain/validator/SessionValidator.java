package com.memecommerce.session.domain.validator;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;

public class SessionValidator {

  public void requireKeys(Session s) {
    if (s == null)
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "session");
    if (s.getUserSub() == null || s.getUserSub().isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "sub");
    if (s.getSessionType() == null)
      throw new SessionCustomException(
          SessionExceptionCode.REQUIRED_FIELD, "sessionType");
  }

  public void validField(String field, String fieldName){
    if (field == null || field.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
  }
}
