package com.memecommerce.product.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxCommandOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteProductApplicationServiceImplV1
    implements DeleteProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 commandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final Supplier<CommerceCatalogOutboxCommandOutboundPortV1> commerceCatalogOutboxCommandOutboundPort;
  private final Clock clock;

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    Instant now = Instant.now(clock);

    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product product = queryService.getById(request.getId());

    policies.validateDelete(request, now, user, product);

    if (request.isFlags()) {
      String catalogOutboxId = generateId();
      String catalogPayloadJson = payloadJson(product, ProductStatus.DELETED);
      SoftDeleteRestoreProductTxnCommand command = SoftDeleteRestoreProductTxnCommand.softDelete(
          product.getId(),
          user.getSub(),
          product.getStatus(),
          product.getVer(),
          now,
          catalogOutboxId,
          catalogPayloadJson);
      if (!product.getStatus().equals(ProductStatus.REVIEW_PENDING)) {
        commerceCatalogOutboxCommandOutboundPort.get().createOutbox(
            CreateCommerceCatalogOutboxCommand.of(
                catalogOutboxId,
                "PRODUCT",
                product.getId(),
                "DELETED",
                catalogPayloadJson
            )
        );
      }
      commandService.softDelete(command);
    }else{
      String catalogOutboxId = generateId();
      String catalogPayloadJson = payloadJson(product, product.getPreviousStatus());
      SoftDeleteRestoreProductTxnCommand command = SoftDeleteRestoreProductTxnCommand.restore(
          product.getId(),
          user.getSub(),
          product.getStatus(),
          product.getPreviousStatus(),
          product.getVer(),
          now,
          catalogOutboxId,
          catalogPayloadJson);
      if (!product.getStatus().equals(ProductStatus.REVIEW_PENDING)) {
        commerceCatalogOutboxCommandOutboundPort.get().createOutbox(
            CreateCommerceCatalogOutboxCommand.of(
                catalogOutboxId,
                "PRODUCT",
                product.getId(),
                "RESTORED",
                catalogPayloadJson
            )
        );
      }
      commandService.restore(command);
    }
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }

  private String payloadJson(Product product, ProductStatus status) {
    return "{"
        + jsonField("id", product.getId()) + ","
        + jsonField("name", product.getName()) + ","
        + jsonField("description", product.getDescription()) + ","
        + jsonField("price", product.getPrice().toPlainString()) + ","
        + jsonField("color", product.getColor().getCode()) + ","
        + jsonField("size", product.getSize().getCode()) + ","
        + jsonField("ownerSub", product.getUserSub()) + ","
        + jsonField("ownerNickname", product.getOwnerNickname()) + ","
        + jsonField("coverImageKey", product.getCoverImageKey()) + ","
        + jsonArrayField("tags", product.getTags().stream().map(String::valueOf).toList()) + ","
        + "\"searchable\":" + (status != ProductStatus.DELETED && product.isSearchable()) + ","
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
        + String.join(",", values.stream()
        .map(DeleteProductApplicationServiceImplV1::jsonValue)
        .toList())
        + "]";
  }

  private static String jsonValue(String value) {
    if (value == null) {
      return "null";
    }
    return "\"" + escapeJson(value) + "\"";
  }

  private static String escapeJson(String value) {
    StringBuilder escaped = new StringBuilder(value.length() + 16);
    for (int i = 0; i < value.length(); i++) {
      char ch = value.charAt(i);
      switch (ch) {
        case '"' -> escaped.append("\\\"");
        case '\\' -> escaped.append("\\\\");
        case '\b' -> escaped.append("\\b");
        case '\f' -> escaped.append("\\f");
        case '\n' -> escaped.append("\\n");
        case '\r' -> escaped.append("\\r");
        case '\t' -> escaped.append("\\t");
        default -> {
          if (ch < 0x20) {
            escaped.append(String.format("\\u%04x", (int) ch));
          } else {
            escaped.append(ch);
          }
        }
      }
    }
    return escaped.toString();
  }
}
