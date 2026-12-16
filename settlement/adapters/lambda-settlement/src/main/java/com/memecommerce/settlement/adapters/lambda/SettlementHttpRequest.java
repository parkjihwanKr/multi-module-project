package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.stream.Collectors;

final class SettlementHttpRequest {
  private SettlementHttpRequest() {}

  static <T> T readBody(APIGatewayV2HTTPEvent event, Class<T> type) throws JsonProcessingException {
    var body = JsonMapperFactory.defaultMapper().readValue(new ApiGwV2RequestAdapter(event).body(), type);
    var violations = ValidatorHolder.VALIDATOR.validate(body);
    if (!violations.isEmpty()) throw new IllegalArgumentException(
        violations.stream().map(ConstraintViolation::getMessage).sorted()
            .collect(Collectors.joining(", ")));
    return body;
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}
