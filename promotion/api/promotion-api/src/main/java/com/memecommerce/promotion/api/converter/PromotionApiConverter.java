package com.memecommerce.promotion.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.ConfirmPaymentDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.PatchDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RefundDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RejectDto;
import com.memecommerce.promotion.api.parser.PromotionApiParser;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import java.time.Instant;

public class PromotionApiConverter {
  private PromotionApiConverter(){}

  public static RegisterPromotionRequest toRegisterRequest(String sub, RegisterDto dto){
    Instant startAt = PromotionApiParser.parseInstant(dto.getStartAt());
    Instant endAt = PromotionApiParser.parseInstant(dto.getEndAt());
    PromotionApiParser.validatePeriod(startAt, endAt);
    return RegisterPromotionRequest.of(
        sub,
        dto.getProductId(),
        dto.getType(),
        dto.getTitle(),
        dto.getDescription(),
        PromotionApiParser.parseBigDecimal(dto.getPromotionFee()),
        startAt, endAt);
  }

  public static PatchPromotionRequest toPatchRequest(String sub, String id, PatchDto dto){
    Instant startAt = PromotionApiParser.parseInstant(dto.getStartAt());
    Instant endAt = PromotionApiParser.parseInstant(dto.getEndAt());
    PromotionApiParser.validatePeriod(startAt, endAt);
    return PatchPromotionRequest.of(
        sub,
        id,
        dto.getStatus(),
        dto.getTitle(),
        dto.getDescription(),
        PromotionApiParser.parseBigDecimal(dto.getPromotionFee()),
        startAt, endAt,
        dto.getCancelReason());
  }

  public static RejectPromotionRequest toRejectRequest(String sub, String id, RejectDto dto){
    return RejectPromotionRequest.of(sub, id, dto.getCancelReason());
  }

  public static RefundPromotionRequest toRefundRequest(String sub, String id, RefundDto dto) {
    return RefundPromotionRequest.of(sub, id, dto.getCancelReason(), dto.getIdempotencyKey());
  }

  public static ApplyPromotionRequest toApplyRequest(String sub, String id, boolean flags){
    return ApplyPromotionRequest.of(sub, id, flags);
  }

  public static ConfirmPromotionPaymentRequest toConfirmPaymentRequest(
      String sub, String id, ConfirmPaymentDto dto) {
    return ConfirmPromotionPaymentRequest.of(
        sub,
        id,
        dto.getPaymentKey(),
        Long.parseLong(dto.getAmount()),
        dto.getIdempotencyKey(),
        dto.getCurrency());
  }

  public static SoftDeleteOrRestorePromotionRequest toSoftDeleteOrRestoreRequest(
      String sub, String id, boolean flags){
    return SoftDeleteOrRestorePromotionRequest.of(sub, id, flags);
  }

  public static GetMyPromotionPageRequest toGetMyPromotionPageRequest(
      String sub, PageRequest pageRequest){
    return GetMyPromotionPageRequest.of(sub, pageRequest);
  }

  public static GetPromotionSummaryPageRequest toGetPromotionSummaryPageRequest(
      PageRequest pageRequest){
    return GetPromotionSummaryPageRequest.of(pageRequest);
  }

  public static GetPromotionRegistrationPeriodRequest toGetPromotionRegistrationPeriodRequest(
      String sub, String type, String startAt, String endAt){
    return GetPromotionRegistrationPeriodRequest.of(sub, type, startAt, endAt);
  }

  public static GetPromotionPerformanceRequest toGetPerformanceRequest(
      String sub, String id){
    return GetPromotionPerformanceRequest.of(sub, id);
  }
}
