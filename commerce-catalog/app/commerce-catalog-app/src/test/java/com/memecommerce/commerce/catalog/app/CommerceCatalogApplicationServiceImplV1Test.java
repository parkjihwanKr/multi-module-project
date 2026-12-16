package com.memecommerce.commerce.catalog.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CommerceCatalogApplicationServiceImplV1Test {

  @Test
  void policyViolationCatalogCannotBeReadByPublicDetail() {
    var service = service((type, id) -> { throw new AssertionError("차단 상품의 조회수를 변경하면 안 됩니다."); }, catalog(CommerceCatalogStatus.POLICY_VIOLATION));
    var failure = org.junit.jupiter.api.Assertions.assertThrows(
        com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException.class,
        () -> service.getItem("id"));
    assertEquals(404, failure.getStatus());
  }

  @Test
  void incrementsViewCountOnlyForOnSaleCatalog() {
    AtomicInteger incrementCalls = new AtomicInteger();
    CommerceMetricCommandOutboundPortV1 metric = (targetType, targetId) -> {
      incrementCalls.incrementAndGet();
      return 8L;
    };

    GetCommerceCatalogItemResponse onSaleResponse = service(metric, catalog(CommerceCatalogStatus.ON_SALE)).getItem("id");
    assertEquals(1, incrementCalls.get());
    assertEquals(8L, onSaleResponse.getViewCount());

    GetCommerceCatalogItemResponse pendingResponse = service(metric, catalog(CommerceCatalogStatus.REVIEW_PENDING)).getItem("id");
    assertEquals(1, incrementCalls.get());
    assertEquals(7L, pendingResponse.getViewCount());
  }

  private static CommerceCatalogApplicationServiceImplV1 service(
      CommerceMetricCommandOutboundPortV1 metric,
      CommerceCatalog catalog
  ) {
    CommerceCatalogQueryServiceV1 queryService = new CommerceCatalogQueryServiceV1() {
      @Override
      public PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query) {
        throw new UnsupportedOperationException();
      }

      @Override
      public CommerceCatalog getById(String id) {
        return catalog;
      }

      @Override
      public boolean checkDuplicateName(String name) {
        return false;
      }
    };
    return new CommerceCatalogApplicationServiceImplV1(new CatalogPolicies(), metric, queryService);
  }

  private static CommerceCatalog catalog(CommerceCatalogStatus status) {
    return CommerceCatalog.builder()
        .id("PRODUCT#id")
        .sourceId("id")
        .sourceType(CommerceCatalogSourceType.PRODUCT)
        .catalogType(CommerceCatalogType.PRODUCT)
        .status(status)
        .name("상품")
        .viewCount(7L)
        .build();
  }
}
