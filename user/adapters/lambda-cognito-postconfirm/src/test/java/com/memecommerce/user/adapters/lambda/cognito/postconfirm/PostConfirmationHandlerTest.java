package com.memecommerce.user.adapters.lambda.cognito.postconfirm;

import static org.junit.jupiter.api.Assertions.*;

import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PostConfirmationHandlerTest {
  @Test void lambdaRuntimeCanConstructDefaultHandlerWithoutEventOrAwsCalls() {
    var handler = new PostConfirmationHandler();
    assertNull(handler.handleRequest(null, null));
    var event = new CognitoUserPoolPostConfirmationEvent();
    assertSame(event, handler.handleRequest(event, null));
  }

  @Test void injectedConstructorStillRejectsNull() {
    assertThrows(NullPointerException.class, () -> new PostConfirmationHandler(null));
  }

  @Test void validEventUsesInjectedServiceAndPreservesEvent() {
    var captured = new AtomicReference<PostConfirmRequest>();
    var handler = new PostConfirmationHandler(captured::set);
    var request = new CognitoUserPoolPostConfirmationEvent.Request();
    request.setUserAttributes(Map.of("sub", "buyer", "email", "buyer@example.invalid", "nickname", "buyer"));
    var event = new CognitoUserPoolPostConfirmationEvent();
    event.setTriggerSource("PostConfirmation_ConfirmSignUp");
    event.setUserPoolId("ap-northeast-2_test");
    event.setRequest(request);
    assertSame(event, handler.handleRequest(event, null));
    assertEquals("buyer", captured.get().getSub());
    assertEquals("buyer@example.invalid", captured.get().getEmail());
  }
}
