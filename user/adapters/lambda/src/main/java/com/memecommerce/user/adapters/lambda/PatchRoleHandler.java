package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.response.PatchRoleResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// ?占쎈쪟 ?占쎌젙
/*
 * Lambda name : patch-role-adapters-${DeployEnv}
 * Route Path  : PATCH /v1/users/role
 */
@Slf4j
public class PatchRoleHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserApplicationServiceV1 userApplicationService;
  public PatchRoleHandler(){
    this(PlatformWiring.userApplicationService());
  }
  public PatchRoleHandler(UserApplicationServiceV1 userApplicationService){
    this.userApplicationService = userApplicationService;
  }
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  // JavaTimeModule ?占쎈줉 ?占쎌씤
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      // 1) ?占쎌쬆???占쎌슜?占쎌씤吏?
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(req);

      // 2) ?占쎈쾭 DTO ??占쏙옙?占쏀솕
      UserRequestDto.PatchRoleDto dto
          = OM.readValue(req.body(), PatchRoleDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 6) ??占쏙옙 蹂占??占쎄났???占쎌젙?????占쎌씪 硫뷂옙? 援먯껜
      PatchRoleResponse response = userApplicationService.patchRole(
          UserApiConverter.toPatchRoleCommand(sub, dto));

      // 7) ?占쎈떟 援ъ꽦
      StandardResponse<PatchRoleResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    }  catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "?占쎌껌 蹂몃Ц JSON ?占쎌떛 ?占쎈쪟", t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict("USER-CONDITION-FAILED","?占쏙옙?占?李얠쓣 ???占쎄굅??踰꾩쟾 誘몃ℓ占??占쎈쪟", t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}

