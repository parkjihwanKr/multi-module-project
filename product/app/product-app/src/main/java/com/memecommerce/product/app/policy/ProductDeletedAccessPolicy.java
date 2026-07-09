package com.memecommerce.product.app.access;

import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.query.usecase.result.GetProductSummaryResult;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductDeletedAccessPolicy {

  private static final String ROLE_ADMIN = "ADMIN";
  private static final String ROLE_SELLER = "SELLER";

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  public void validateDeletedSummaryAccess(GetProductSummaryPageRequest request) {
    if (request == null) {
      return;
    }
    if (request.getStatus() == null
        || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus())) {
      return;
    }
    if (!canAccessDeletedProducts(request.getOwnerSub())) {
      throw new SecurityException("soft deleted products are not accessible for this role");
    }
  }

  public boolean canAccessDeletedProducts(String sub) {
    UserIdentitySnapshot identity = getIdentitySnapshot(sub);
    if (identity == null || identity.getRole() == null) {
      return false;
    }

    String role = identity.getRole();
    return ROLE_ADMIN.equals(role) || ROLE_SELLER.equals(role);
  }

  public List<GetProductSummaryResult> filterDeletedProducts(
      List<GetProductSummaryResult> products,
      String sub
  ) {
    if (products == null || products.isEmpty() || canAccessDeletedProducts(sub)) {
      return products;
    }

    return products.stream()
        .filter(product -> product.getStatus() != ProductStatus.DELETED)
        .toList();
  }

  private UserIdentitySnapshot getIdentitySnapshot(String sub) {
    if (sub == null || sub.isBlank()) {
      return null;
    }
    return userQueryOutboundPort.getIdentitySnapshot(sub);
  }
}
