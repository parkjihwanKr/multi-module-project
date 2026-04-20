package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.adapters.lambda.converter.ProductDraftCreatedStreamCommandConverter;
import com.memecommerce.product.port.service.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ProductDraftCreatedStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final ProductEventApplicationServiceV1 productEventApplicationService;

  public ProductDraftCreatedStreamHandler() {
    this(PlatformWiring.productEventApplicationService());
  }

  public ProductDraftCreatedStreamHandler(
      ProductEventApplicationServiceV1 productEventApplicationService) {
    this.productEventApplicationService = Objects.requireNonNull(productEventApplicationService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishProductDraftCreatedToQueueCommand command =
          ProductDraftCreatedStreamCommandConverter.toCommand(event);

      if (command == null || command.getMessages().isEmpty()) return null;

      productEventApplicationService.publishDraftCreated(command);
      return null;
    } catch (Exception e) {
      log.error("ProductDraftCreatedStreamHandler failed", e);
      throw e;
    }
  }
}
