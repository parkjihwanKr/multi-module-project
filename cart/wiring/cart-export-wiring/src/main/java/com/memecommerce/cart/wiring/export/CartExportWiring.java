package com.memecommerce.cart.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.cart.infra.export.repository.CartDdbAdapterV1;
import com.memecommerce.cart.infra.export.service.CartOutboundPortImplV1;
import com.memecommerce.cart.infra.export.validator.CartOutboundValidator;
import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CartExportWiring {
  private CartExportWiring(){}
  private static final String CARTS_TABLE =
      Optional.ofNullable(System.getenv("CARTS_TABLE"))
          .orElse("memeowhub-carts");
  private static final LazyWiring<CartDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CartExportWiring.class);
  private static final LazyWiring<CartOutboundValidator> cartValidator =
      new LazyWiring<>(CartExportWiring.class);

  public static CartOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new CartOutboundPortImplV1(adapter(dynamoDbClient));
  }

  private static CartDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(() -> new CartDdbAdapterV1(dynamoDbClient, CARTS_TABLE, validator()));
  }

  private static CartOutboundValidator validator() {
    return cartValidator.get(() -> new CartOutboundValidator());
  }
}
