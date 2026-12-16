package com.memecommerce.product.app;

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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteProductApplicationServiceImplV1 implements DeleteProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 commandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final Clock clock;

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    // 1) 시간 측정
    Instant now = Instant.now(clock);

    // 2) 사용자 신원 조회
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    // 3) 상품 조회
    Product product = queryService.getById(request.getId());

    // 4) 삭제 정책 검증
    policies.validateDelete(request, now, user, product);

    // 5) 플래그에 따른 소프트 딜리트/재생 로직
    if (request.isFlags()) {
      String catalogOutboxId = generateId();
      String catalogPayloadJson = payloadJson(product, ProductStatus.DELETED);
      SoftDeleteRestoreProductTxnCommand command =
          SoftDeleteRestoreProductTxnCommand.softDelete(
              product.getId(),
              user.getSub(),
              product.getStatus(),
              product.getVer(),
              now,
              catalogOutboxId,
              catalogPayloadJson);
      commandService.softDelete(command);
    } else {
      String catalogOutboxId = generateId();
      String catalogPayloadJson = payloadJson(product, product.getPreviousStatus());
      SoftDeleteRestoreProductTxnCommand command =
          SoftDeleteRestoreProductTxnCommand.restore(
              product.getId(),
              user.getSub(),
              product.getStatus(),
              product.getPreviousStatus(),
              product.getVer(),
              now,
              catalogOutboxId,
              catalogPayloadJson);
      commandService.restore(command);
    }
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }

  private String payloadJson(Product product, ProductStatus status) {
    return "{"
        + jsonField("id", product.getId())
        + ","
        + jsonField("name", product.getName())
        + ","
        + jsonField("description", product.getDescription())
        + ","
        + jsonField("price", product.getPrice().toPlainString())
        + ","
        + jsonField("category", product.getCategory().getCode())
        + ","
        + jsonArrayField(
            "color", product.getColor().stream().map(value -> value.getCode()).toList())
        + ","
        + jsonArrayField("size", product.getSize().stream().map(value -> value.getCode()).toList())
        + ","
        + jsonField("ownerSub", product.getUserSub())
        + ","
        + jsonField("ownerNickname", product.getOwnerNickname())
        + ","
        + jsonField("thumbnailImageKey", product.getThumbnailProductImageKey())
        + ","
        + jsonArrayField("certificatesToString", product.getCertificateKeyList())
        + ","
        + "\"certVisibility\":"
        + product.isCertVisibility()
        + ","
        + jsonArrayField("tags", product.getTags().stream().map(String::valueOf).toList())
        + ","
        + jsonField("status", status.getCode())
        + ","
        + jsonField("createdAt", UseCaseSupport.isoInstant(product.getCreatedAt()))
        + ","
        + jsonField("saleStartAt", UseCaseSupport.isoInstant(product.getSaleStartAt()))
        + ","
        + jsonField("saleEndAt", UseCaseSupport.isoInstant(product.getSaleEndAt()))
        + "}";
  }

  private static String jsonField(String fieldName, String value) {
    return "\"" + fieldName + "\":" + jsonValue(value);
  }

  private static String jsonArrayField(String fieldName, List<String> values) {
    return "\""
        + fieldName
        + "\":["
        + String.join(
            ",", values.stream().map(DeleteProductApplicationServiceImplV1::jsonValue).toList())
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
