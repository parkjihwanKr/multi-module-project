package com.memecommerce.product.infra.mapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.ddb.constants.ProductDdbExpressions;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;

class ProductTxnRequestMapperTest {

  @Test
  void approvalUpdateDoesNotContainUnusedExpressionValues() {
    Update update =
        ProductTxnRequestMapper.buildUpdateProductStatus(
            "products",
            ApproveRejectProductTxnCommand.of(
                "admin",
                "product-1",
                "owner",
                "name",
                "nickname",
                "outbox-1",
                "PRODUCT_APPROVED",
                7L,
                "catalog-1",
                null,
                ProductStatus.ACTIVE),
            ProductStatus.ACTIVE,
            Instant.parse("2026-07-17T00:00:00Z"));

    String expressions = update.updateExpression() + " " + update.conditionExpression();
    assertTrue(expressions.contains(ProductDdbExpressions.valueExpectedVer()));
    assertTrue(
        update.expressionAttributeValues().containsKey(ProductDdbExpressions.valueExpectedVer()));
    for (Map.Entry<String, AttributeValue> value : update.expressionAttributeValues().entrySet()) {
      assertTrue(
          expressions.contains(value.getKey()),
          () -> "Unused DynamoDB expression value: " + value.getKey());
    }
  }
}
