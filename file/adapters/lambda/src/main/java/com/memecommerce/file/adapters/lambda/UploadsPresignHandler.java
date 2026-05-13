package com.memecommerce.file.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.file.api.converter.FileApiConverter;
import com.memecommerce.file.api.dto.FileRequestDto;
import com.memecommerce.file.api.view.FileView;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.file.wiring.FileWiring;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.wiring.UserWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UploadsPresignHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final FileApplicationServiceV1 fileApplicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  public UploadsPresignHandler() {
    this(FileWiring.fileApplicationService(UserWiring.useOutboundPort()));
  }

  public UploadsPresignHandler(FileApplicationServiceV1 fileApplicationService) {
    this.fileApplicationService = Objects.requireNonNull(fileApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) ?占쎌슜???占쎌쬆 ?占쎈낫占?寃占?
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "沅뚰븳???占쎌뒿?占쎈떎.", t0);

      // 2) Presign ?占쎌껌 DTO占??占쎌떛?占쎄퀬 寃占?
      FileRequestDto.PresignDto dto =
          OM.readValue(req.body(), FileRequestDto.PresignDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations), t0);
      }

      // 3) Presign ?占쎌껌??application service占??占쎈떖
      PresignResult presignResult =
          fileApplicationService.presign(
              FileApiConverter.toPresignUploadsCommand(dto, sub));

      // 4) Presign ?占쎈떟??view占?蹂????諛섑솚
      FileView view = FileView.toView(presignResult);
      StandardResponse<FileView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, ctx.getAwsRequestId());
    } catch (BusinessException e) {
      String errorCode = e.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, e.getMessage(), t0);
    } catch (Exception e) {
      log.warn("presign error: {}", e.toString());
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}

