package com.memecommerce.promotion.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.ApproveFinalDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.PatchDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RejectDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.StockAllocationDto;
import com.memecommerce.promotion.api.parser.PromotionApiParser;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.ApproveRequesterPromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionMonthlyScheduleRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.ProcessDailyPromotionPerformanceRequest;
import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PromotionApiConverter {
  private PromotionApiConverter() {}

  public static RegisterPromotionRequest toRegisterRequest(
      String sub, String role, RegisterDto dto) {
    return RegisterPromotionRequest.builder()
        .sub(sub)
        .role(role)
        .targetType(dto.getTargetType())
        .targetId(dto.getTargetId())
        .targetName(dto.getTargetName())
        .targetStatus(dto.getTargetStatus())
        .targetSaleStartAt(dto.getTargetSaleStartAt())
        .targetSaleEndAt(dto.getTargetSaleEndAt())
        .type(dto.getType())
        .title(dto.getTitle())
        .description(dto.getDescription())
        .promotionFee(dto.getPromotionFee())
        .startAt(dto.getStartAt())
        .endAt(dto.getEndAt())
        .timeZone(dto.getTimeZone())
        .stockAllocations(toStockAllocations(dto.getStockAllocations()))
        .salesLimit(dto.getSalesLimit())
        .timeSaleUnitPrice(dto.getTimeSaleUnitPrice())
        .build();
  }

  public static PatchPromotionRequest toPatchRequest(String sub, String id, PatchDto dto) {
    return PatchPromotionRequest.of(
        sub,
        id,
        dto.getStatus(),
        dto.getTitle(),
        dto.getDescription(),
        dto.getPromotionFee(),
        dto.getStartAt(),
        dto.getEndAt());
  }

  public static ApprovePromotionRequest toApproveRequest(
      String sub, String role, String id, boolean flags, RejectDto dto) {
    return ApprovePromotionRequest.of(
        sub, role, id, flags, dto == null ? null : dto.getCancelReason());
  }

  public static SoftDeleteOrRestorePromotionRequest toSoftDeleteOrRestoreRequest(
      String sub, String id, boolean flags) {
    return SoftDeleteOrRestorePromotionRequest.of(sub, id, flags);
  }

  public static GetMyPromotionPageRequest toGetMyPromotionPageRequest(
      String sub, PageRequest pageRequest, String status) {
    return GetMyPromotionPageRequest.of(sub, pageRequest, status);
  }

  public static GetPromotionSummaryPageRequest toGetPromotionSummaryPageRequest(
      PageRequest pageRequest, String status) {
    return GetPromotionSummaryPageRequest.of(pageRequest, status);
  }

  public static GetPromotionRegistrationPeriodRequest toGetPromotionRegistrationPeriodRequest(
      String sub, String type, String startAt, String endAt, String timeZone) {
    return GetPromotionRegistrationPeriodRequest.of(sub, type, startAt, endAt, timeZone);
  }

  public static GetPromotionMonthlyScheduleRequest toGetPromotionMonthlyScheduleRequest(
      String sub, String type, String month, String timeZone) {
    return GetPromotionMonthlyScheduleRequest.of(sub, type, month, timeZone);
  }

  public static GetPromotionPerformanceRequest toGetPerformanceRequest(String sub, String id) {
    return GetPromotionPerformanceRequest.of(sub, id);
  }

  public static ApproveRequesterPromotionFinalRequest toApproveRequesterFinalRequest(
      String sub, String role, String id, boolean flags, ApproveFinalDto dto) {
    return ApproveRequesterPromotionFinalRequest.of(
        sub,
        role,
        id,
        flags,
        dto == null || dto.getRejectReason() == null ? null : dto.getRejectReason().getCode(),
        dto == null || dto.getRejectReason() == null ? null : dto.getRejectReason().getDetail());
  }

  public static ApprovePromotionFinalRequest toApproveFinalRequest(
      String sub, String role, String id, boolean flags, ApproveFinalDto dto) {
    return ApprovePromotionFinalRequest.of(
        sub,
        role,
        id,
        flags,
        dto == null || dto.getRejectReason() == null ? null : dto.getRejectReason().getCode(),
        dto == null || dto.getRejectReason() == null ? null : dto.getRejectReason().getDetail());
  }

  public static ProcessPromotionScheduleRequest toProcessScheduleRequest(
      Map<String, Object> event) {
    if (event == null) throw new IllegalArgumentException("프로모션 스케줄 이벤트가 필요합니다.");

    String targetType = PromotionApiParser.stringValue(event, "targetType");
    String targetId = PromotionApiParser.stringValue(event, "targetId");
    return ProcessPromotionScheduleRequest.of(
        PromotionApiParser.stringValue(event, "process"),
        PromotionApiParser.stringValue(event, "promotionId"),
        targetType == null ? "PRODUCT" : targetType,
        targetId == null ? PromotionApiParser.stringValue(event, "productId") : targetId);
  }

  public static ProcessDailyPromotionPerformanceRequest toProcessDailyPerformanceRequest(
      Map<String, Object> event) {
    if (event == null) {
      throw new IllegalArgumentException("프로모션 일별 성과 집계 이벤트가 필요합니다.");
    }
    return ProcessDailyPromotionPerformanceRequest.of(
        PromotionApiParser.stringValue(event, "promotionId"),
        PromotionApiParser.stringValue(event, "aggregationDate"));
  }

  private static List<TimeSaleStockAllocation> toStockAllocations(
      List<StockAllocationDto> allocations) {
    // 배정 정보가 없는 일반 프로모션은 빈 목록으로 전달한다.
    if (allocations == null) {
      return List.of();
    }
    return allocations.stream()
        .map(
            allocation ->
                new TimeSaleStockAllocation(
                    allocation.getColor(),
                    allocation.getSize(),
                    Objects.requireNonNull(allocation.getQuantity(), "행사 배정 수량은 필수입니다.")))
        .toList();
  }
}
