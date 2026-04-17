package com.memecommerce.user.infra.validator;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class UserAttributeValidator {

  public void validateItem(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty())
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);

    requireNonBlank(item, UserDdbConstants.FIELD_SUB);
  }

  private void requireNonBlank(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, fieldName);
    }
  }
}
