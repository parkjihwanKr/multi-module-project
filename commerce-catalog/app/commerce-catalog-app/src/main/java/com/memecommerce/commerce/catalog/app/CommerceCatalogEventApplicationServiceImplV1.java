package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogEventApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogCommandServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.usecase.command.ProjectCommerceCatalogCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogEventApplicationServiceImplV1 implements
    CommerceCatalogEventApplicationServiceV1 {

  private final CommerceCatalogCommandServiceV1 commandService;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public void project(ProjectCommerceCatalogCommand command) {
    requireProjectCommand(command);

    SerializeProductCatalogCommand catalogCommand =
        commerceCatalogOutboxOutboundPort.deserialize(command.getPayloadJson());

    validateSourceId(command, catalogCommand);

    CommerceCatalogCommand baseCommand =
        toCommerceCatalogCommand(catalogCommand, command, command.getOccurredAt().toString());

    switch (command.getEventType()) {
      case "CREATED" -> commandService.create(baseCommand);

      case "UPDATED" ->
          commandService.update(
              CommerceCatalogCommand.patch(
                  baseCommand,
                  catalogCommand.getName(),
                  catalogCommand.getDescription(),
                  catalogCommand.getPrice(),
                  catalogCommand.getColor(),
                  catalogCommand.getSize(),
                  catalogCommand.getCoverImageKey(),
                  catalogCommand.getTags(),
                  catalogCommand.isSearchable(),
                  catalogCommand.getSearchBoostScore(),
                  catalogCommand.getSaleStartAt(),
                  catalogCommand.getSaleEndAt()
              )
          );

      case "APPROVED" ->
          commandService.approve(CommerceCatalogCommand.approve(baseCommand));

      case "REJECTED" ->
          commandService.reject(CommerceCatalogCommand.reject(baseCommand));

      case "RESTORED" ->
          commandService.restore(CommerceCatalogCommand.restore(baseCommand));

      case "DELETED" ->
          commandService.delete(CommerceCatalogCommand.softDelete(baseCommand));

      default ->
          throw new CommerceCatalogCustomException(
              CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }
  }

  private static CommerceCatalogCommand toCommerceCatalogCommand(
      SerializeProductCatalogCommand catalogCommand,
      ProjectCommerceCatalogCommand command,
      String projectedAt
  ) {
    return CommerceCatalogCommand.of(
        catalogCommand.getId(),
        commandSourceType(command),
        commandCatalogType(command),
        catalogCommand.getName(),
        catalogCommand.getDescription(),
        catalogCommand.getPrice(),
        catalogCommand.getColor(),
        catalogCommand.getSize(),
        catalogCommand.getOwnerSub(),
        catalogCommand.getOwnerNickname(),
        catalogCommand.getCoverImageKey(),
        catalogCommand.getTags(),
        catalogCommand.isSearchable(),
        catalogCommand.getSearchBoostScore(),
        catalogCommand.getStatus(),
        catalogCommand.getCreatedAt(),
        projectedAt,
        catalogCommand.getSaleStartAt(),
        catalogCommand.getSaleEndAt()
    );
  }

  private static String commandSourceType(ProjectCommerceCatalogCommand command) {
    return CommerceCatalogSourceType.fromCode(command.getSourceType()).getCode();
  }

  private static String commandCatalogType(ProjectCommerceCatalogCommand command) {
    CommerceCatalogSourceType sourceType = CommerceCatalogSourceType.fromCode(command.getSourceType());
    if (sourceType == CommerceCatalogSourceType.PRODUCT) {
      return CommerceCatalogType.PRODUCT.getCode();
    }
    return CommerceCatalogType.EMOJI_ITEM.getCode();
  }

  private static void requireProjectCommand(
      ProjectCommerceCatalogCommand command) {
    if (command == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_PROJECT_COMMAND);
    }

    if (command.getPayloadJson() == null || command.getPayloadJson().isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_CATALOG_PAYLOAD);
    }
  }

  private static void validateSourceId(
      ProjectCommerceCatalogCommand command, SerializeProductCatalogCommand catalogCommand) {
    if (catalogCommand == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_CATALOG_PAYLOAD);
    }

    if (!command.getSourceId().equals(catalogCommand.getId())) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.SOURCE_ID_MISMATCH);
    }
  }
}
