package com.memecommerce.user.infra.cognito.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.memecommerce.user.domain.exception.UserCustomException;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;
class UserEmailIdentityAdapterTest {
  final CognitoIdentityProviderClient client = mock(CognitoIdentityProviderClient.class);
  final UserEmailIdentityAdapterV1 adapter = new UserEmailIdentityAdapterV1(client);
  GetUserResponse user(String email, boolean verified) {
    return GetUserResponse.builder().userAttributes(
        AttributeType.builder().name("sub").value("user").build(),
        AttributeType.builder().name("email").value(email).build(),
        AttributeType.builder().name("email_verified").value(Boolean.toString(verified)).build()).build();
  }
  @Test void retryAfterDatabaseFailureDoesNotVerifyConsumedCodeAgain() {
    when(client.getUser(any(GetUserRequest.class))).thenReturn(user("new@example.com", true));
    assertEquals("new@example.com", adapter.verify("token", "new@example.com", "123456"));
    verify(client, never()).verifyUserAttribute(any(VerifyUserAttributeRequest.class));
  }
  @Test void verifiesPendingAddressAndReadsAuthoritativeResult() {
    when(client.getUser(any(GetUserRequest.class))).thenReturn(user("old@example.com", true), user("new@example.com", true));
    assertEquals("new@example.com", adapter.verify("token", "new@example.com", "123456"));
    verify(client).verifyUserAttribute(argThat((VerifyUserAttributeRequest r) -> "email".equals(r.attributeName()) && "123456".equals(r.code())));
  }
  @Test void wrongCodeRetainsCauseAndNeverReturnsEmail() {
    when(client.getUser(any(GetUserRequest.class))).thenReturn(user("old@example.com", true));
    var cause = CodeMismatchException.builder().build();
    when(client.verifyUserAttribute(any(VerifyUserAttributeRequest.class))).thenThrow(cause);
    var result = assertThrows(UserCustomException.class, () -> adapter.verify("token", "new@example.com", "123456"));
    assertSame(cause, result.getCause());
    assertEquals(400, result.getStatus());
  }
  @Test void mismatchedVerifiedAddressCannotBeSaved() {
    when(client.getUser(any(GetUserRequest.class))).thenReturn(user("old@example.com", true), user("other@example.com", true));
    assertThrows(UserCustomException.class, () -> adapter.verify("token", "new@example.com", "123456"));
  }
  @Test void tokenSubjectMustMatchSessionOwner() {
    when(client.getUser(any(GetUserRequest.class))).thenReturn(user("old@example.com", true));
    assertThrows(UserCustomException.class, () -> adapter.requireSubject("token", "other"));
  }
}
