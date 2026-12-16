package com.memecommerce.commerce.catalog.infra.consumer.event.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.consumer.event.repository.CommerceCatalogConsumerEventDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.schedule.CommerceCatalogSaleScheduleRegistrationService;
import com.memecommerce.commerce.catalog.port.consumer.event.service.CommerceCatalogConsumerEventServiceV1;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.ProjectCommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.SerializeProductCatalogCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogConsumerEventServiceImplV1 
    implements CommerceCatalogConsumerEventServiceV1 {

  private final CommerceCatalogConsumerEventDdbAdapterV1 adapter;
  private final Clock clock;
  private final ObjectMapper om;
  private final CommerceCatalogSaleScheduleRegistrationService saleScheduleRegistrationService;

  @Override
  public void projection(ProjectCommerceCatalogCommand command) {
    requireProjectCommand(command);

    if ("STOCK_STATUS_CHANGED".equals(command.getEventType())) {
      if (!"PRODUCT".equals(command.getSourceType())) throw new IllegalArgumentException("상품 재고 이벤트의 원본 유형이 다릅니다.");
      try {
        JsonNode payload = om.readTree(command.getPayloadJson());
        if (!command.getSourceId().equals(payload.path("id").asText()))
          throw new IllegalArgumentException("상품 재고 이벤트 식별자가 일치하지 않습니다.");
        adapter.patchStockStatus(command.getSourceId(), payload.path("status").asText(),
            payload.path("productVersion").asLong(), command.getOccurredAt());
        adapter.markOutboxProcessed(command.getOutboxId(), Instant.now(clock));
        return;
      } catch (JsonProcessingException exception) {
        throw new IllegalArgumentException("상품 재고 상태 이벤트가 올바르지 않습니다.", exception);
      }
    }

    SerializeProductCatalogCommand catalogCommand = deserialize(command.getPayloadJson());

    validateSourceId(command, catalogCommand);

    CommerceCatalogCommand baseCommand =
        toCommerceCatalogCommand(catalogCommand, command, command.getOccurredAt().toString());

    CommerceCatalogCommand projectedCommand;
    switch (command.getEventType()) {
      case "CREATED" -> {
        adapter.create(baseCommand);
        projectedCommand = baseCommand;
      }

      case "UPDATED" -> {
        projectedCommand = CommerceCatalogCommand.patch(
            baseCommand,
            catalogCommand.getName(),
            catalogCommand.getDescription(),
            catalogCommand.getPrice(),
            catalogCommand.getCategory(),
            catalogCommand.getColor(),
            catalogCommand.getSize(),
            catalogCommand.getCertificatesToString(),
            catalogCommand.isCertVisibility(),
            catalogCommand.getCoverImageKey(),
            catalogCommand.getTags(),
            catalogCommand.isSearchable(),
            catalogCommand.getSearchBoostScore(),
            catalogCommand.getSaleStartAt(),
            catalogCommand.getSaleEndAt());
        adapter.update(projectedCommand);
      }

      case "APPROVED" -> {
        projectedCommand = CommerceCatalogCommand.approve(
            resolveApprovedStatus(baseCommand, Instant.now(clock)));
        boolean approvalProjected = adapter.approve(projectedCommand);
        if (approvalProjected) {
          saleScheduleRegistrationService.register(
              // Payload id는 validateSourceId에서 Outbox sourceId와 일치함을 확인한 실제 원본 식별자다.
              command.getSourceType(), catalogCommand.getId(),
              Instant.parse(catalogCommand.getSaleStartAt()), Instant.parse(catalogCommand.getSaleEndAt()),
              catalogCommand.getStatus());
        }
      }

      // 밈모지의 초안·최종안 검토는 판매 승인과 별개의 상태 전이다.
      // 이 이벤트에서는 판매 스케줄을 등록하지 않는다.
      case "DRAFT_APPROVED" -> {
        projectedCommand = baseCommand.toBuilder().status("REVIEW_PENDING").build();
        adapter.create(projectedCommand);
      }

      case "DRAFT_REJECTED" -> {
        projectedCommand = baseCommand.toBuilder().status("REJECTED").build();
        adapter.create(projectedCommand);
      }

      case "FINALS_SUBMITTED" -> {
        projectedCommand = baseCommand.toBuilder().status("REVIEW_PENDING").build();
        adapter.update(projectedCommand);
      }

      case "FINALS_APPROVED" -> {
        // 최종 관리 승인 시에는 초안 단계에서 만든 Catalog row에 판매 조건을 반영한다.
        // 원본 PAYMENT_PENDING은 카탈로그 등록 대기로 저장하고 결제 전에는 노출하지 않는다.
        projectedCommand = CommerceCatalogCommand.patch(
            baseCommand.toBuilder().status("REGISTRATION_PENDING").build(),
            catalogCommand.getName(),
            catalogCommand.getDescription(),
            catalogCommand.getPrice(),
            catalogCommand.getCategory(),
            catalogCommand.getColor(),
            catalogCommand.getSize(),
            catalogCommand.getCertificatesToString(),
            catalogCommand.isCertVisibility(),
            catalogCommand.getCoverImageKey(),
            catalogCommand.getTags(),
            false,
            catalogCommand.getSearchBoostScore(),
            catalogCommand.getSaleStartAt(),
            catalogCommand.getSaleEndAt());
        adapter.update(projectedCommand);
      }

      case "FINALS_REJECTED" -> {
        projectedCommand = CommerceCatalogCommand.reject(baseCommand);
        adapter.reject(projectedCommand);
      }

      case "PAYMENT_CONFIRMED" -> {
        projectedCommand = CommerceCatalogCommand.approve(
            resolveApprovedStatus(baseCommand, Instant.now(clock)));
        boolean approvalProjected = adapter.approve(projectedCommand);
        if (approvalProjected) {
          saleScheduleRegistrationService.register(
              command.getSourceType(), catalogCommand.getId(),
              Instant.parse(catalogCommand.getSaleStartAt()), Instant.parse(catalogCommand.getSaleEndAt()),
              catalogCommand.getStatus());
        }
      }

      case "REJECTED" -> {
        projectedCommand = CommerceCatalogCommand.reject(baseCommand);
        adapter.reject(projectedCommand);
      }

      case "RESTORED" -> {
        projectedCommand = CommerceCatalogCommand.restore(baseCommand);
        adapter.restore(projectedCommand);
      }

      case "DELETED" -> {
        projectedCommand = CommerceCatalogCommand.softDelete(baseCommand);
        adapter.delete(projectedCommand);
      }

      default ->
          throw new CommerceCatalogCustomException(
              CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }

    // Projection과 판매 스케줄 등록까지 성공한 메시지만 완료 상태로 전이한다.
    // 예외가 발생하면 SQS 부분 배치 실패로 반환되어 Outbox는 PENDING 상태로 남는다.
    adapter.markOutboxProcessed(command.getOutboxId(), Instant.now(clock));

  }

  static CommerceCatalogCommand resolveApprovedStatus(
      CommerceCatalogCommand command,
      Instant now) {
    Instant saleStartAt = Instant.parse(command.getSaleStartAt());
    Instant saleEndAt = Instant.parse(command.getSaleEndAt());
    String status = !saleStartAt.isAfter(now) && saleEndAt.isAfter(now)
        ? "ON_SALE"
        : "COMING_SOON";
    // sourceStatus GSI는 공개 Catalog 상태로 조회한다. 원본 PAYMENT_CONFIRMED를 유지하면
    // MEME_EMOJI#ON_SALE 조건을 사용하는 ALL/MEME_EMOJI 목록에서 누락된다.
    return command.toBuilder().status(status).sourceStatus(status).build();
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
        catalogCommand.getCategory(),
        catalogCommand.getColor(),
        catalogCommand.getSize(),
        catalogCommand.getCertificatesToString(),
        catalogCommand.isCertVisibility(),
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
        catalogCommand.getSaleEndAt(),
        catalogCommand.getImageKeyList()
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

  public SerializeProductCatalogCommand deserialize(String payloadToJson) {
    if (payloadToJson == null || payloadToJson.isBlank()) {
      throw new IllegalArgumentException("역직렬화할 ProductCatalogPayload는 필수입니다.");
    }

    try {
      JsonNode rootNode = om.readTree(payloadToJson);

      if (rootNode == null || !rootNode.isObject()) {
        throw new IllegalArgumentException(
            "ProductCatalogPayload는 JSON 객체 형식이어야 합니다."
        );
      }

      return SerializeProductCatalogCommand.withImageKeyList(SerializeProductCatalogCommand.of(
          textValue(rootNode, "id"),
          textValue(rootNode, "name"),
          textValue(rootNode, "description"),
          textValue(rootNode, "price"),
          textValue(rootNode, "category"),
          optionCodes(rootNode, "color"),
          optionCodes(rootNode, "size"),
          stringListValue(rootNode, "certificatesToString"),
          booleanValue(rootNode, "certVisibility"),
          textValue(rootNode, "ownerSub"),
          textValue(rootNode, "ownerNickname"),
          firstTextValue(rootNode, "thumbnailImageKey", "coverImageKey"),
          stringListValue(rootNode, "tags"),
          booleanValue(rootNode, "searchable"),
          longValue(rootNode, "searchBoostScore"),
          textValue(rootNode, "status"),
          textValue(rootNode, "createdAt"),
          textValue(rootNode, "saleStartAt"),
          textValue(rootNode, "saleEndAt")
      ), stringListValue(rootNode, "imageKeyList"));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(
          "ProductCatalogPayload 역직렬화에 실패했습니다.",
          e
      );
    }
  }

  private static String textValue(JsonNode rootNode, String fieldName) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return null;
    }

    if (!fieldNode.isTextual()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 문자열 형식이어야 합니다."
      );
    }

    return fieldNode.textValue();
  }

  private static String firstTextValue(JsonNode rootNode, String... fieldNames) {
    for (String fieldName : fieldNames) {
      String value = textValue(rootNode, fieldName);
      if (value != null) {
        return value;
      }
    }
    return null;
  }

  private static List<String> optionCodes(JsonNode root, String field) {
    JsonNode value = root.path(field);
    if (value.isMissingNode() || value.isNull()) return List.of();
    if (value.isTextual()) return List.of(value.textValue());
    if (!value.isArray()) throw new IllegalArgumentException(field + "는 문자열 배열이어야 합니다.");
    return toStringList(value, field);
  }

  private static List<String> stringListValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return Collections.emptyList();
    }

    if (!fieldNode.isArray()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 문자열 배열 형식이어야 합니다."
      );
    }

    return toStringList(fieldNode, fieldName);
  }

  private static List<String> toStringList(
      JsonNode arrayNode,
      String fieldName
  ) {
    List<String> values = new java.util.ArrayList<>(arrayNode.size());

    for (JsonNode elementNode : arrayNode) {
      if (elementNode == null
          || elementNode.isNull()
          || !elementNode.isTextual()
          || elementNode.textValue().isBlank()) {
        throw new IllegalArgumentException(
            fieldName + "에는 빈 문자열이 포함될 수 없습니다."
        );
      }

      values.add(elementNode.textValue());
    }

    return List.copyOf(values);
  }

  private static boolean booleanValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return false;
    }

    if (!fieldNode.isBoolean()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) boolean 형식이어야 합니다."
      );
    }

    return fieldNode.booleanValue();
  }

  private static Long longValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return null;
    }

    if (!fieldNode.canConvertToLong()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) Long 형식이어야 합니다."
      );
    }

    return fieldNode.longValue();
  }
}
