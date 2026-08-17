package com.memecommerce.product.app;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductEventTypes;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.UUID;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveRejectProductApplicationServiceImplV1
    implements ApproveRejectProductApplicationServiceV1 {

  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationOutboundPortV1 notificationOutboundPort;

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    String id = request.getId();
    String sub = request.getSub();
    boolean approve = request.isFlags();

    userQueryOutboundPort.validAdminRole(sub);

    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    ApproveRejectProductTxnResult result = null;
    if (approve) {
      result = productCommandService.approve(
          ApproveRejectProductTxnCommand.of(
              sub,
              id,
              before.getUserSub(),
              before.getName(),
              before.getOwnerNickname(),
              UUID.randomUUID().toString(),
              ProductEventTypes.PRODUCT_APPROVED,
              before.getVer(),
              generateId(),
              catalogPayloadJson(before, ProductStatus.COMING_SOON)));
    }else{
      result = productCommandService.reject(
          ApproveRejectProductTxnCommand.of(
              sub,
              id,
              before.getUserSub(),
              before.getName(),
              before.getOwnerNickname(),
              UUID.randomUUID().toString(),
              ProductEventTypes.PRODUCT_REJECTED,
              before.getVer(),
              generateId(),
              catalogPayloadJson(before, ProductStatus.REJECTED)));
    }
    notificationOutboundPort.createOutbox(
        approve
            ? CreateNotificationOutboxCommand.approve(
                before.getUserSub(),
                sub,
                result.getId(),
                before.getName(),
                before.getOwnerNickname())
            : CreateNotificationOutboxCommand.reject(
                before.getUserSub(),
                sub,
                result.getId(),
                before.getName(),
                before.getOwnerNickname()));

    return ApproveRejectProductResponse.of(
        result.getId(),
        result.getStatus().getCode(),
        result.getUpdatedAt(),
        approve);
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }

  private String catalogPayloadJson(Product product, ProductStatus status) {
    return "{"
        + jsonField("id", product.getId()) + ","
        + jsonField("name", product.getName()) + ","
        + jsonField("description", product.getDescription()) + ","
        + jsonField("price", product.getPrice().toPlainString()) + ","
        + jsonField("category", product.getCategory().getCode()) + ","
        + jsonField("color", product.getColor().getCode()) + ","
        + jsonField("size", product.getSize().getCode()) + ","
        + jsonField("ownerSub", product.getUserSub()) + ","
        + jsonField("ownerNickname", product.getOwnerNickname()) + ","
        + jsonField("thumbnailImageKey", product.getThumbnailProductImageKey()) + ","
        + jsonArrayField("certificatesToString", product.getCertificateKeyList()) + ","
        + "\"certVisibility\":" + product.isCertVisibility() + ","
        + jsonArrayField("tags", product.getTags().stream().map(String::valueOf).toList()) + ","
        + "\"searchable\":" + product.isSearchable() + ","
        + "\"searchBoostScore\":" + product.getSearchBoostScore() + ","
        + jsonField("status", status.getCode()) + ","
        + jsonField("createdAt", UseCaseSupport.isoInstant(product.getCreatedAt())) + ","
        + jsonField("saleStartAt", UseCaseSupport.isoInstant(product.getSaleStartAt())) + ","
        + jsonField("saleEndAt", UseCaseSupport.isoInstant(product.getSaleEndAt()))
        + "}";
  }

  private static String jsonField(String fieldName, String value) {
    return "\"" + fieldName + "\":" + jsonValue(value);
  }

  private static String jsonArrayField(String fieldName, List<String> values) {
    return "\"" + fieldName + "\":["
        + values.stream().map(ApproveRejectProductApplicationServiceImplV1::jsonValue)
            .collect(java.util.stream.Collectors.joining(","))
        + "]";
  }

  private static String jsonValue(String value) {
    if (value == null) return "null";
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
