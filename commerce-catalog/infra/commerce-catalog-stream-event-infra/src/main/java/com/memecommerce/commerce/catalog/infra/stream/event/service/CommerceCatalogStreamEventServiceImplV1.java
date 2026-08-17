package com.memecommerce.commerce.catalog.infra.stream.event.service;

import com.memecommerce.commerce.catalog.contract.event.CommerceCatalogOutboxQueueMessage;
import com.memecommerce.commerce.catalog.port.stream.event.CommerceCatalogStreamEventServiceV1;
import com.memecommerce.commerce.catalog.port.stream.event.usecase.command.ProjectCommerceCatalogCommand;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogStreamEventServiceImplV1
    implements CommerceCatalogStreamEventServiceV1 {

  private final SqsEventPublisher eventPublisher;
  private final String queueUrl;

  @Override
  public void publish(ProjectCommerceCatalogCommand command) {
    if (command == null) {
      throw new IllegalArgumentException("command must not be null");
    }
    eventPublisher.publish(
        queueUrl,
        new CommerceCatalogOutboxQueueMessage(
            command.getOutboxId(), command.getSourceType(), command.getSourceId(),
            command.getEventType(), command.getPayloadJson(), command.getOccurredAt().toString()));
  }
}
