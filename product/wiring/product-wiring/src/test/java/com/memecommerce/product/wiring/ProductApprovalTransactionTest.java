package com.memecommerce.product.wiring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.product.app.ApproveRejectProductApplicationServiceImplV1;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicyImplV1;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.ddb.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

class ProductApprovalTransactionTest {

  private static final Instant SALE_START = Instant.parse("2026-11-28T00:00:00Z");
  private static final Instant SALE_END = SALE_START.plusSeconds(3600);
  private static final String PRODUCT_ID = "product-1";

  @Test
  void approvalAtSaleStartStoresOnSaleAndPublishesApprovedStatus() {
    assertDecision(SALE_START, true, ProductStatus.ON_SALE, "APPROVED", "onSaleCount");
  }

  @Test
  void approvalBeforeSaleStartStoresComingSoonAndPublishesApprovedStatus() {
    assertDecision(SALE_START.minusSeconds(1), true, ProductStatus.COMING_SOON, "APPROVED", "comingSoonCount");
  }

  @Test
  void approvalAtSaleEndDoesNotOpenSales() {
    assertDecision(SALE_END, true, ProductStatus.COMING_SOON, "APPROVED", "comingSoonCount");
  }

  @Test
  void rejectionWithinSaleWindowStillPublishesRejectedStatus() {
    assertDecision(SALE_START.plusSeconds(1), false, ProductStatus.REJECTED, "REJECTED", "rejectedCount");
  }

  private static void assertDecision(
      Instant now, boolean approve, ProductStatus status, String eventType, String summaryCounter) {
    Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    ProductQueryServiceV1 query = mock(ProductQueryServiceV1.class);
    when(query.getById(PRODUCT_ID)).thenReturn(Product.builder()
        .id(PRODUCT_ID)
        .userSub("seller-1")
        .ownerNickname("판매자")
        .name("상품")
        .price(BigDecimal.TEN)
        .category(ProductCategory.values()[0])
        .tags(List.of())
        .certificateKeyList(List.of())
        .status(ProductStatus.REVIEW_PENDING)
        .createdAt(SALE_START.minusSeconds(3600))
        .saleStartAt(SALE_START)
        .saleEndAt(SALE_END)
        .ver(7L)
        .build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of(
            "status", AttributeValue.fromS(status.getCode()),
            "updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build());
    var repo = new ProductTxnRepositoryImplV1(
        ddb, "products", "product-outbox", "catalog-outbox", new ProductValidator());
    var service = new ApproveRejectProductApplicationServiceImplV1(
        query,
        new ProductCommandServiceImplV1(clock, repo),
        new ProductPoliciesImplV1(new DeleteProductPolicyImplV1(), new ApproveRejectProductPolicyImplV1()),
        mock(UserQueryOutboundPortV1.class),
        mock(NotificationOutboundPortV1.class),
        clock);

    var response = service.approveOrReject(ApproveRejectProductRequest.of("admin-1", PRODUCT_ID, approve));

    var capture = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(capture.capture());
    var transaction = capture.getValue().transactItems();
    assertEquals(status.getCode(), response.getStatus());
    assertEquals(status.getCode(), transaction.get(0).update().expressionAttributeValues()
        .get(ProductDdbExpressions.valueStatus()).s());
    assertTrue(transaction.get(1).update().expressionAttributeNames().containsValue(summaryCounter));
    var catalogEvent = transaction.get(3).put().item();
    assertEquals(eventType, catalogEvent.get("eventType").s());
    assertTrue(catalogEvent.get("payload").s().contains("\"status\":\"" + status.getCode() + "\""));
  }
}
