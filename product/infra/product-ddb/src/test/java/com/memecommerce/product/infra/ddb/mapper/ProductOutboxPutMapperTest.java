package com.memecommerce.product.infra.ddb.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.product.infra.ddb.outbox.ProductOutbox;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.Put;

class ProductOutboxPutMapperTest {

  @Test
  void storesInstantFieldsAsEpochMillisNumbers() {
    Instant now = Instant.parse("2026-07-29T00:00:00Z");
    Put put = ProductOutboxPutMapper.buildPut(
        "products-outbox",
        ProductOutbox.pending(
            "outbox-1",
            "PRODUCT_APPROVED",
            "product-1",
            "user-1",
            "상품",
            "판매자",
            now));

    assertEquals("1785283200000", put.item().get(ProductOutboxPutMapper.FIELD_CREATED_AT).n());
    assertEquals("1785283200000", put.item().get(ProductOutboxPutMapper.FIELD_UPDATED_AT).n());
  }
}
