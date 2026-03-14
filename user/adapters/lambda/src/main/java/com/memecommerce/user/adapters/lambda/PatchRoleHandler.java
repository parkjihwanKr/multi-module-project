package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.api.view.UserView;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.result.PatchRoleResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// error fix
@Slf4j
public class PatchRoleHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserApplicationServiceV1 userApplicationService
      = PlatformWiring.userApplicationService();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  // JavaTimeModule 확인
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      // 1) 인증된 사용자인지?
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(req);

      // 2) 서버 DTO 역직렬화
      UserRequestDto.PatchRoleDto dto
          = OM.readValue(req.body(), PatchRoleDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 6) 역할 변경 성공이 확정된 뒤 파일 메타 교체
      PatchRoleResult result = userApplicationService.requestPatchRoleAndReturn(
          UserApiConverter.toPatchRoleCommand(sub, dto));

      // 7) 응답 구성
      UserView view = UserView.toRoleView(
          result.getNickname(), result.getNewRole(), result.getStatus(),
          result.getUserFileSnapshotResultList());

      StandardResponse<UserView> payload = StandardResponse.ok(view); 

      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    }  catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict("USER-CONDITION-FAILED","유저를 찾을 수 없거나 버전 미매칭 오류", t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}
