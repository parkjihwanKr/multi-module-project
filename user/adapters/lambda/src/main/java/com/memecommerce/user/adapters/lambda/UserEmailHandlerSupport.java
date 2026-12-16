package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.auth.CookieUtils;
import com.memecommerce.platform.lambda.http.auth.OriginValidator;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.api.converter.UserEmailApiConverter;
import com.memecommerce.user.api.dto.UserEmailRequestDto;
import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.UserEmailResponse;
import jakarta.validation.Validation;
import java.util.Objects;

public abstract class UserEmailHandlerSupport
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserEmailApplicationServiceV1 applicationService;
  private final String operation;

  UserEmailHandlerSupport(UserEmailApplicationServiceV1 applicationService, String operation) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
    this.operation = operation;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) 세션 인증과 쿠키 요청의 출처를 검증한다.
      var request = new ApiGwV2RequestAdapter(event);
      String method = "change".equals(operation) ? "PATCH" : "POST";
      if (!method.equalsIgnoreCase(event.getRequestContext().getHttp().getMethod()))
        return ApiErrorResponses.notAllowedMethod(
            "HTTP-METHOD-001", "허용하지 않는 HTTP 메서드입니다.", startedAtNanos);
      OriginValidator.requireAllowedOrigin(request.headers(), System.getenv("CORS_ORIGIN"));
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("USER-EMAIL-AUTH", "로그인이 필요합니다.", startedAtNanos);
      String session = CookieUtils.getCookie(event.getCookies(), "__Host-sessionId");
      if (session == null)
        session = CookieUtils.extractCookie(request.headers(), "__Host-sessionId");
      if (session == null || session.isBlank())
        return ApiErrorResponses.forbidden("USER-EMAIL-AUTH", "세션 쿠키가 필요합니다.", startedAtNanos);

      // 2) API 입력을 Application Request로 변환한다.
      UserEmailResponse result;
      if ("resend".equals(operation)) {
        result = applicationService.resend(UserEmailApiConverter.resend(sub, session));
      } else {
        var dto =
            JsonMapperFactory.defaultMapper().readValue(request.body(), UserEmailRequestDto.class);
        if (dto == null) throw new IllegalArgumentException("요청 본문은 필수입니다.");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
          if (!factory.getValidator().validate(dto).isEmpty())
            throw new IllegalArgumentException("이메일 또는 인증 코드 형식이 올바르지 않습니다.");
        }
        result =
            "verify".equals(operation)
                ? applicationService.verify(UserEmailApiConverter.verify(sub, session, dto))
                : applicationService.change(UserEmailApiConverter.change(sub, session, dto));
      }
      // 3) 인증 토큰과 코드를 응답에 노출하지 않는다.
      return ApiSuccessResponses.ok(
          StandardResponse.ok(result),
          startedAtNanos,
          context == null ? "" : context.getAwsRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (GlobalCustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException
        | com.fasterxml.jackson.core.JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "USER-EMAIL-INPUT", "이메일 또는 인증 코드 입력이 올바르지 않습니다.", startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      if (context != null)
        context
            .getLogger()
            .log("UserEmail request failed: " + exception.getClass().getSimpleName());
      return ApiErrorResponses.serverError(
          "USER-EMAIL-SERVER", "이메일 변경 처리에 실패했습니다.", startedAtNanos);
    }
  }
}
