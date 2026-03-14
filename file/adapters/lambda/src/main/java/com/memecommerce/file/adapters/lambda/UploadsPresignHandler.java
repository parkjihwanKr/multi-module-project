package com.memecommerce.file.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.file.api.converter.FileApiConverter;
import com.memecommerce.file.api.dto.FileRequestDto;
import com.memecommerce.file.api.view.FileView;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UploadsPresignHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final FileApplicationServiceV1 fileApplicationService
      = PlatformWiring.fileApplicationService();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  // JavaTimeModule 공통화 주입
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
    try {
      // 1) 사용자 검증
      String sub = AuthClaims.extractSub(req);
      if(sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "권한이 없습니다.", t0);

      // 2) Body 파싱 + DTO 검증
      FileRequestDto.PresignDto dto =
          OM.readValue(req.body(), FileRequestDto.PresignDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 3) File Presign 요청
      PresignResult uploadsPresignResult
          = fileApplicationService.presign(
              FileApiConverter.toPresignUploadsCommand(dto, sub));
      
      // 4) 응답 뷰
      FileView view = FileView.toView(uploadsPresignResult);
      StandardResponse<FileView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, ctx.getAwsRequestId());
    } catch (DomainException be) {
      String errorCode = be.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, be.getMessage(), t0);
    } catch (Exception e) {
      log.warn("presign error: {}", e.toString());
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}
