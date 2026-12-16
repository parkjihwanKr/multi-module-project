package com.memecommerce.user.infra.cognito.service;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.cognito.service.UserEmailIdentityPortV1;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;

@RequiredArgsConstructor
public final class UserEmailIdentityAdapterV1 implements UserEmailIdentityPortV1 {
  private final CognitoIdentityProviderClient client;

  @Override
  public void requireSubject(String token, String sub) {
    var user = get(token);
    if (!sub.equals(attribute(user, "sub"))) throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public String change(String token, String email) {
    var response = call(() -> client.updateUserAttributes(UpdateUserAttributesRequest.builder()
        .accessToken(token).userAttributes(AttributeType.builder().name("email").value(email).build()).build()));
    return response.codeDeliveryDetailsList().stream().filter(d -> "email".equals(d.attributeName()))
        .map(CodeDeliveryDetailsType::destination).findFirst().orElse("");
  }

  @Override
  public String resend(String token) {
    return call(() -> client.getUserAttributeVerificationCode(GetUserAttributeVerificationCodeRequest.builder()
        .accessToken(token).attributeName("email").build())).codeDeliveryDetails().destination();
  }

  @Override
  public String verify(String token, String email, String code) {
    // 1) Cognito 검증 후 DB 저장 응답이 유실된 재시도도 복구한다.
    var current = get(token);
    if (email.equals(attribute(current, "email")) && "true".equals(attribute(current, "email_verified"))) return email;
    call(() -> client.verifyUserAttribute(VerifyUserAttributeRequest.builder()
        .accessToken(token).attributeName("email").code(code).build()));
    var verified = get(token);
    if (!email.equals(attribute(verified, "email")) || !"true".equals(attribute(verified, "email_verified")))
      throw new UserCustomException(UserExceptionCode.EMAIL_NOT_VERIFIED);
    return email;
  }

  private GetUserResponse get(String token) {
    return call(() -> client.getUser(GetUserRequest.builder().accessToken(token).build()));
  }

  private static String attribute(GetUserResponse user, String name) {
    return user.userAttributes().stream().filter(a -> name.equals(a.name())).map(AttributeType::value).findFirst().orElse("");
  }

  private <T> T call(Supplier<T> action) {
    try {
      return action.get();
    } catch (CodeMismatchException | ExpiredCodeException e) {
      throw failure(UserExceptionCode.EMAIL_CODE_INVALID, e);
    } catch (AliasExistsException e) {
      throw failure(UserExceptionCode.EMAIL_ALREADY_EXISTS, e);
    } catch (TooManyRequestsException | LimitExceededException e) {
      throw failure(UserExceptionCode.EMAIL_RATE_LIMITED, e);
    } catch (NotAuthorizedException e) {
      throw failure(UserExceptionCode.UNAUTHORIZED_USER, e);
    } catch (InvalidParameterException e) {
      throw failure(UserExceptionCode.EMAIL_NOT_VERIFIED, e);
    } catch (SdkException e) {
      throw failure(UserExceptionCode.EMAIL_IDENTITY_FAILED, e);
    }
  }

  private static UserCustomException failure(UserExceptionCode code, Throwable cause) {
    var exception = new UserCustomException(code);
    exception.initCause(cause);
    return exception;
  }
}
