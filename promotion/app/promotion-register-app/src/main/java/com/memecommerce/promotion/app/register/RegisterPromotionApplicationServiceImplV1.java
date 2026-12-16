package com.memecommerce.promotion.app.register;

import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.domain.entity.TimeSaleDetails;
import com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.promotion.app.register.policy.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;
import java.time.Duration;
import java.util.Set;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionApplicationServiceImplV1
    implements RegisterPromotionApplicationServiceV1 {

  private final RegisterPromotionServiceV1 service;
  private final RegisterPromotionPolicyImplV1 policy;
  private final NotificationOutboundPortV1 notificationOutboundPort;
  private final String notificationAdminTargetKey;
  private final Supplier<ProductQueryOutboundPortV1> productQueryOutboundPortSupplier;
  private final Supplier<InventoryQueryOutboundPortV1> inventoryQueryOutboundPortSupplier;
  private final CommerceCatalogQueryOutboundPortV1 catalogQueryOutboundPort;

  public RegisterPromotionApplicationServiceImplV1(RegisterPromotionServiceV1 service,
      RegisterPromotionPolicyImplV1 policy, NotificationOutboundPortV1 notifications, String adminKey,
      ProductQueryOutboundPortV1 products, InventoryQueryOutboundPortV1 inventory) {
    this(service, policy, notifications, adminKey,
        products == null ? null : () -> products,
        inventory == null ? null : () -> inventory,
        null);
  }

  public RegisterPromotionApplicationServiceImplV1(
      RegisterPromotionServiceV1 service,
      RegisterPromotionPolicyImplV1 policy,
      NotificationOutboundPortV1 notifications,
      String adminKey) {
    this(service, policy, notifications, adminKey,
        (Supplier<ProductQueryOutboundPortV1>) null, null, null);
  }

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    try {
      return registerValidated(request);
    } catch (PromotionCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw PromotionCustomException.operationFailed("프로모션 등록에 실패했습니다.", exception);
    }
  }

  private static String physicalTimeSalePrice(RegisterPromotionRequest request, java.math.BigDecimal regularPrice) {
    var salePrice = request.getTimeSaleUnitPrice() == null ? regularPrice : request.getTimeSaleUnitPrice();
    if (regularPrice == null || salePrice.signum() <= 0 || salePrice.compareTo(regularPrice) > 0)
      TimeSalePromotionPolicy.invalid("타임세일 판매가는 현재 상품 판매가 이하여야 합니다.");
    return salePrice.toPlainString();
  }

  private RegisterPromotionResponse registerValidated(RegisterPromotionRequest request) {
    PromotionType promotionType = PromotionType.from(request.getType());
    if (request.getTimeSaleUnitPrice() != null
        && (promotionType != PromotionType.TIME_SALE || !"PRODUCT".equals(request.getTargetType())))
      TimeSalePromotionPolicy.invalid("타임세일 판매가는 실물 상품 타임세일에서만 설정할 수 있습니다.");

    // 1) 같은 대상에 같은 프로모션 타입이 이미 있으면 등록하지 않는다.
    if (service.existsByTargetIdAndType(request.getTargetId(), promotionType)) {
      throw new PromotionCustomException(PromotionExceptionCode.ALREADY_EXISTS);
    }

    // 2) 프로모션 유형과 판매 대상에 따라 실제 판매 정보·기간·행사 배정 조건을 검증한다.
    //    디지털 타임세일은 Catalog 포트만 사용하고, 상품 타임세일에서만 Product/Inventory Supplier를 평가한다.
    ProductSalesSnapshot actualProduct = null;
    var timeSaleDetails = TimeSaleDetails.none();
    if (promotionType == PromotionType.TIME_SALE && !"PRODUCT".equals(request.getTargetType())) {
      // 2-1) EmojiItem 타임세일: 지원 대상(EMOJI/MEME_EMOJI)인지 확인하고 실물 재고 옵션 배정을 금지한다.
      TimeSalePromotionPolicy.validateAllocations(request.getTargetType(), request.getStockAllocations());
      if (catalogQueryOutboundPort == null) throw PromotionCustomException.operationFailed("타임세일 카탈로그 조회 구성이 필요합니다.", null);

      // 2-2) Catalog의 서버 스냅샷을 조회해 신청자의 실제 소유권과 판매 가능 상태를 확인한다.
      var target = catalogQueryOutboundPort.getSnapshotByTarget(
          GetCommerceCatalogQuery.of(request.getTargetId(), request.getTargetType()));
      if (!request.getSub().equals(target.getOwnerSub()))
        throw new PromotionCustomException(PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
      if (!java.util.Set.of("ON_SALE", "COMING_SOON").contains(target.getStatus()))
        TimeSalePromotionPolicy.invalid("판매 중이거나 판매 예정인 아이템만 타임세일에 등록할 수 있습니다.");
      policy.validateTimeSaleTargetSalePeriod(target.getSaleStartAt(), target.getSaleEndAt(),
          request.getStartAt(), request.getEndAt());
      if (target.getPrice() == null || target.getPrice().signum() <= 0)
        TimeSalePromotionPolicy.invalid("타임세일 판매 가격은 0보다 커야 합니다.");

      // 2-3) 클라이언트 가격 대신 서버 가격을 저장한다. 선택 판매 한도가 없으면 공식 종료 시각까지 판매한다.
      //      실제 원본 판매 기간의 포함 여부는 행사 준비 트랜잭션에서도 다시 확인한다.
      timeSaleDetails = new TimeSaleDetails(request.getStockAllocations(),
          target.getPrice().toPlainString(), request.getSalesLimit());

    } else if (promotionType == PromotionType.TIME_SALE) {
      if (request.getSalesLimit() != null)
        TimeSalePromotionPolicy.invalid("상품 타임세일의 판매 한도는 옵션별 배정 재고로 지정합니다.");
      // 2-4) 상품 타임세일: 옵션별 행사 배정의 개수·중복을 검증한 뒤 필요한 외부 포트만 초기화한다.
      com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy.validateAllocations(
          request.getTargetType(), request.getStockAllocations());
      if (productQueryOutboundPortSupplier == null || inventoryQueryOutboundPortSupplier == null)
        throw PromotionCustomException.operationFailed("타임세일 상품·재고 조회 구성이 필요합니다.", null);
      var productQueryOutboundPort = productQueryOutboundPortSupplier.get();
      var inventoryQueryOutboundPort = inventoryQueryOutboundPortSupplier.get();

      // 2-5) 실제 Product 판매 스냅샷으로 소유권과 ON_SALE/COMING_SOON 상태를 검증한다.
      actualProduct = productQueryOutboundPort.getOnSalesSnapshot(request.getTargetId());
      if (!request.getSub().equals(actualProduct.getOwnerSub()))
        throw new PromotionCustomException(PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
      if (!Set.of("ON_SALE", "COMING_SOON").contains(actualProduct.getStatus()))
        TimeSalePromotionPolicy.invalid("판매 중이거나 판매 예정인 상품만 타임세일에 등록할 수 있습니다.");

      // 2-6) 타임세일 시작·종료가 실제 상품 판매 기간 안에 포함되는지 검증한다.
      policy.validateTimeSaleTargetSalePeriod(
          actualProduct.getSaleStartAt(),
          actualProduct.getSaleEndAt(),
          request.getStartAt(),
          request.getEndAt());
      for (var allocation : request.getStockAllocations()) {
        // 2-7) 각 옵션의 현재 판매 가능 재고가 행사 배정 수량 이상인지 확인한다.
        //      등록 이후의 재고 변동은 행사 준비 단계의 조건부 트랜잭션으로 다시 보호한다.
        var stock =
            inventoryQueryOutboundPort.getById(allocation.inventoryId(actualProduct.getId()));
        if (stock.getAvailableQty() == null || stock.getAvailableQty() < allocation.getQuantity())
          com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy.invalid(
              "행사 배정 수량이 현재 판매 가능 재고를 초과합니다.");
      }
      // 2-8) 검증된 배정 목록과 서버 상품 가격을 행사 상세 정보로 저장한다.
      timeSaleDetails =
          new com.memecommerce.promotion.domain.entity.TimeSaleDetails(
              request.getStockAllocations(), physicalTimeSalePrice(request, actualProduct.getPrice()));
    } else {
      // 2-9) 일반 프로모션: 타임세일 전용 판매 한도를 금지하고,
      //      대상 판매 기간 포함 여부 및 판매 중인 대상의 판매 종료까지 최소 7일 조건을 검증한다.
      if (request.getSalesLimit() != null)
        TimeSalePromotionPolicy.invalid("판매 한도는 디지털 타임세일에만 지정할 수 있습니다.");
      policy.validateTargetSalePeriod(
          request.getTargetStatus(),
          request.getTargetSaleStartAt(),
          request.getTargetSaleEndAt(),
          request.getStartAt(),
          request.getEndAt());
    }

    // 3) 프로모션 등록 정책 검증
    policy.validate(
        request.getSub(),
        request.getTargetId(),
        request.getStartAt(),
        request.getEndAt(),
        request.getTimeZone(),
        promotionType,
        0);

    // 4) 다주 프로모션도 각 월요일~일요일 주간별로 공통 최대 7건을 검증
    for (var weekStart = request.getStartAt();
        !weekStart.isAfter(request.getEndAt());
        weekStart = weekStart.plus(Duration.ofDays(7))) {
      var weekEnd = weekStart.plus(Duration.ofDays(7)).minus(Duration.ofMinutes(1));
      policy.validateWeeklyCapacity(service.countOverlappingRegistrationPeriod(weekStart, weekEnd));
    }

    // 5) 클라이언트가 보낸 금액 대신 서버 요금표로 금액을 재계산해 검증
    policy.validatePromotionFee(
        promotionType,
        request.getStartAt(),
        request.getEndAt(),
        request.getTimeZone(),
        request.getPromotionFee());

    // 6) 프로모션 등록
    Promotion promotion =
        service.register(
            RegisterPromotionCommand.of(
                    request.getSub(),
                    PromotionTargetType.from(request.getTargetType()),
                    request.getTargetId(),
                    actualProduct == null ? request.getTargetName() : actualProduct.getName(),
                    actualProduct == null ? request.getTargetStatus() : actualProduct.getStatus(),
                    actualProduct == null
                        ? request.getTargetSaleStartAt()
                        : actualProduct.getSaleStartAt(),
                    actualProduct == null
                        ? request.getTargetSaleEndAt()
                        : actualProduct.getSaleEndAt(),
                    promotionType,
                    request.getTitle(),
                    request.getDescription(),
                    request.getPromotionFee(),
                    request.getStartAt(),
                    request.getEndAt())
                .withTimeSaleDetails(timeSaleDetails));

    // 7) 관리자 검토 알림은 outbox로 비동기 전달한다.
    notificationOutboundPort.createOutbox(
        CreateNotificationOutboxCommand.promotionDraftCreatedForAdmin(
            notificationAdminTargetKey,
            promotion.getUserSub(),
            promotion.getId(),
            promotion.getTargetType().getCode(),
            promotion.getTargetId()));

    return RegisterPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getTargetName(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()));
  }
}
