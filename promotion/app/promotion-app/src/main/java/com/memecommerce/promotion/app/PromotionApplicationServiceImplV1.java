package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.GetPromotionListResponse;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionApplicationServiceImplV1 implements PromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(request.getSub());

    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(request.getProductId());

    policies.validateRegister(
        request.getSub(),
        request.getProductId(),
        productSalesSnapshot.getId(),
        productSalesSnapshot.getOwnerSub(),
        productSalesSnapshot.getSaleStartAt(),
        productSalesSnapshot.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    Promotion promotion = commandService.register(
        RegisterPromotionCommand.from(request));

    UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();

    notificationCommandOutboundPort.sendPromotionDraft(
        SendPromotionDraftCommand.of(
            adminIdentitySnapshot.getSub(),
            promotion.getId(),
            productSalesSnapshot.getId(),
            productSalesSnapshot.getName(),
            seller.getNickname()));

    return RegisterPromotionResponse.from(promotion);
  }

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    Promotion before = queryService.getById(request.getId());

    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

    policies.validatePatch(before, request, productSalesSnapshot);

    Promotion after = commandService.patch(PatchPromotionCommand.from(request));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Promotion before = queryService.getById(request.getId());
    policies.validateReject(before.getStatus(), request.getCancelReason());

    Promotion after = commandService.patch(
        PatchPromotionCommand.reject(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Promotion before = queryService.getById(request.getId());
    policies.validateApply(before.getStatus(), null);

    Promotion after = commandService.patch(
        PatchPromotionCommand.apply(request, before));
    return PatchPromotionResponse.from(after);
  }

  @Override
  public GetPromotionListResponse getPromotionList(GetPromotionListRequest request) {
    List<Promotion> promotionList = queryService.getList(GetPromotionListQuery.from(request));

    return GetPromotionListResponse.from(promotionList);
  }
}
