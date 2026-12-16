package com.memecommerce.product.app.query;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.product.app.query.policy.GetProductPolicyV1;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.domain.entity.*;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.List;
import org.junit.jupiter.api.Test;

class GetProductVariantStockTest {
  private final ProductQueryServiceV1 products = mock(ProductQueryServiceV1.class);
  private final InventoryQueryOutboundPortV1 inventory = mock(InventoryQueryOutboundPortV1.class);
  private final GetProductApplicationServiceImplV1 service = new GetProductApplicationServiceImplV1(
      products, mock(GetProductPolicyV1.class), mock(UserQueryOutboundPortV1.class),
      mock(CommerceMetricCommandOutboundPortV1.class), mock(CommerceMetricQueryOutboundPortV1.class), inventory);

  @Test
  void ownerAndPublicReceiveCurrentStockIncludingSoldOutVariants() {
    var product = Product.builder().id("p").userSub("owner").tags(List.of())
        .color(List.of(ProductColor.BLACK, ProductColor.WHITE))
        .size(List.of(ProductSize.M, ProductSize.L))
        .inventoryIds(List.of("p#BLACK#M", "p#WHITE#L")).build();
    when(products.getById("p")).thenReturn(product);
    when(inventory.getById("p#BLACK#M")).thenReturn(InventorySnapshot.of("p#BLACK#M", 3L, 2L, 5L));
    when(inventory.getById("p#WHITE#L")).thenReturn(InventorySnapshot.of("p#WHITE#L", 0L, 1L, 1L));
    for (String sub : new String[] {"owner", null}) {
      var response = service.getDetails(GetProductDetailsRequest.of(sub, "p"));
      assertEquals(2, response.getVariants().size());
      var first = response.getVariants().get(0);
      assertEquals("BLACK", first.getColor());
      assertEquals("M", first.getSize());
      assertEquals(3L, first.getQuantity());
      assertEquals(3L, first.getAvailableQty());
      assertEquals(2L, first.getReservedQty());
      assertEquals(5L, first.getTotalQty());
      assertEquals(0L, response.getVariants().get(1).getQuantity());
    }
    verify(inventory, never()).getById("p#BLACK#L");
  }

  @Test
  void legacySingleOptionUsesProductInventory() {
    when(products.getById("p")).thenReturn(Product.builder().id("p").userSub("owner").tags(List.of())
        .color(List.of(ProductColor.BLACK)).size(List.of(ProductSize.M)).build());
    when(inventory.getById("p")).thenReturn(InventorySnapshot.of("p", 4L, 1L, 5L));
    var response = service.getDetails(GetProductDetailsRequest.of("owner", "p"));
    assertEquals("p", response.getVariants().get(0).getInventoryId());
    assertEquals(4L, response.getVariants().get(0).getQuantity());
  }

  @Test
  void legacyMultipleOptionsDoNotInventStockAllocation() {
    when(products.getById("p")).thenReturn(Product.builder().id("p").userSub("owner").tags(List.of())
        .color(List.of(ProductColor.BLACK)).size(List.of(ProductSize.M, ProductSize.L)).build());
    assertTrue(service.getDetails(GetProductDetailsRequest.of("owner", "p")).getVariants().isEmpty());
    verifyNoInteractions(inventory);
  }
}
