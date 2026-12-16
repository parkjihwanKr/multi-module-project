package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.PatchRoleResponse;
import com.memecommerce.user.wiring.UserWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// ?占쎈쪟 ?占쎌젙
/*
 * Lambda name : patch-role-adapters-${DeployEnv}
 * Route Path  : PATCH /v1/users/role
 */
@Slf4j
public class PatchRoleHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserApplicationServiceV1 applicationService;

  public PatchRoleHandler() {
    this(UserWiring.applicationService());
  }

  public PatchRoleHandler(UserApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  // JavaTimeModule 등록 확인
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) 인증된 사용자인지?
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(req);

      // 2) 서버 DTO 역직렬화
      UserRequestDto.PatchRoleDto dto = MAPPER.readValue(req.body(), PatchRoleDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      // 3) 역할 변경 성공이 확정된 뒤 파일 메타 교체
      PatchRoleResponse response =
          applicationService.patchRole(UserApiConverter.toPatchRoleCommand(sub, dto));

      // 4) 응답 구성
      StandardResponse<PatchRoleResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
