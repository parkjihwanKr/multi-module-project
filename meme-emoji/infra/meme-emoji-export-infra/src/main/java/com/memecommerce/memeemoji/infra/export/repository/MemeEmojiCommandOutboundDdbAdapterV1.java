package com.memecommerce.memeemoji.infra.export.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.export.validator.MemeEmojiOutboundValidator;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.port.export.usecase.command.CreateMemeEmojiDraftCommand;
import java.util.UUID;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackOwnerNicknameCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.SubmitMemeEmojiFinalsCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.ConfirmMemeEmojiRegistrationPaymentCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiCatalogOutboxPutMapper;

public class MemeEmojiCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiOutboundValidator validator;
  private final String catalogOutboxTable;

  public MemeEmojiCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      MemeEmojiOutboundValidator validator) {
    this(dynamoDbClient, table, validator, null);
  }

  public MemeEmojiCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      MemeEmojiOutboundValidator validator, String catalogOutboxTable) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiRepositorySupport.requireTable(table);
    this.validator = validator;
    this.catalogOutboxTable = catalogOutboxTable;
  }

  public MemeEmojiPack patchStatus(PatchMemeEmojiPackStatusCommand command, Instant now) {
    validator.validateId(command.getId());
    requireText("previousStatus", command.getPreviousStatus());
    requireText("nextStatus", command.getNextStatus());
    if (now == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "now");
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(MemeEmojiRepositorySupport.pk(command.getId()))
        .conditionExpression(MemeEmojiDdbExpressions.conditionExistId()
            + ("COMING_SOON".equals(command.getPreviousStatus()) && "ON_SALE".equals(command.getNextStatus())
                ? " AND (#status = :previousStatus OR #status = :paymentConfirmed)"
                : " AND #status = :previousStatus"))
        .updateExpression("SET #status = :nextStatus, #updatedAt = :updatedAt ADD #ver :one")
        .expressionAttributeNames(Map.of(
            "#status", MemeEmojiDdbSchema.FIELD_STATUS,
            "#updatedAt", MemeEmojiDdbSchema.FIELD_UPDATED_AT,
            "#ver", MemeEmojiDdbSchema.FIELD_VER))
        .expressionAttributeValues(statusValues(command, now))
        .returnValues(ReturnValue.ALL_NEW)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return MemeEmojiRecordMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      AttributeValue currentStatus = e.item().get(MemeEmojiDdbSchema.FIELD_STATUS);
      if (currentStatus != null && command.getNextStatus().equals(currentStatus.s())) {
        return MemeEmojiRecordMapper.toDomain(e.item());
      }
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND);
    }
  }

  public void confirmRegistrationPayment(
      ConfirmMemeEmojiRegistrationPaymentCommand command, Instant now) {
    validator.validateId(command.getMemeEmojiId());
    if (now == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "now");
    }

    requireText("catalogOutboxTable", catalogOutboxTable);
    String outboxId = "MEME_EMOJI_PAYMENT_CONFIRMED#" + command.getMemeEmojiId();
    if (hasRegistrationOutbox(outboxId)) return;
    MemeEmojiPack pack = MemeEmojiRecordMapper.toDomain(dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(table).key(MemeEmojiRepositorySupport.pk(command.getMemeEmojiId()))
        .consistentRead(true).build()).item());
    if (pack == null) throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND);
    String payload = MemeEmojiRegistrationCatalogPayload.serialize(pack);

    Update request = Update.builder()
        .tableName(table)
        .key(MemeEmojiRepositorySupport.pk(command.getMemeEmojiId()))
        .conditionExpression(
            MemeEmojiDdbExpressions.conditionExistId()
                + " AND (#status = :paymentPending OR #status = :paymentConfirmed) AND #ver = :expectedVer")
        .updateExpression(
            "SET #status = :paymentConfirmed, #updatedAt = :updatedAt ADD #ver :one")
        .expressionAttributeNames(Map.of(
            "#status", MemeEmojiDdbSchema.FIELD_STATUS,
            "#updatedAt", MemeEmojiDdbSchema.FIELD_UPDATED_AT,
            "#ver", MemeEmojiDdbSchema.FIELD_VER))
        .expressionAttributeValues(Map.of(
            ":paymentPending", AttributeValue.fromS("PAYMENT_PENDING"),
            ":paymentConfirmed", AttributeValue.fromS("PAYMENT_CONFIRMED"),
            ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
            ":expectedVer", AttributeValue.fromN(Long.toString(pack.getVer())),
            ":one", AttributeValue.fromN("1")))
        .build();

    try {
      dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(
          TransactWriteItem.builder().update(request).build(),
          TransactWriteItem.builder().put(MemeEmojiCatalogOutboxPutMapper.buildPaymentConfirmedMemeEmojiOutboxPut(
              catalogOutboxTable, outboxId, command.getMemeEmojiId(), payload, now)).build()).build());
    } catch (TransactionCanceledException e) {
      if (hasRegistrationOutbox(outboxId)) return;
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND);
    }
  }

  private static Map<String, AttributeValue> statusValues(PatchMemeEmojiPackStatusCommand command, Instant now) {
    Map<String, AttributeValue> values = new java.util.LinkedHashMap<>(Map.of(
        ":previousStatus", AttributeValue.fromS(command.getPreviousStatus()),
        ":nextStatus", AttributeValue.fromS(command.getNextStatus()),
        ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        ":one", AttributeValue.fromN("1")));
    if ("COMING_SOON".equals(command.getPreviousStatus()) && "ON_SALE".equals(command.getNextStatus())) {
      values.put(":paymentConfirmed", AttributeValue.fromS("PAYMENT_CONFIRMED"));
    }
    return values;
  }

  private boolean hasRegistrationOutbox(String outboxId) {
    return !dynamoDbClient.getItem(GetItemRequest.builder().tableName(catalogOutboxTable)
        .key(Map.of("id", AttributeValue.fromS(outboxId))).consistentRead(true).build()).item().isEmpty();
  }

  public void createDraft(CreateMemeEmojiDraftCommand command, Instant now) {
    MemeEmojiPack draft = new MemeEmojiFactory().createInitialDraft(
        UUID.randomUUID().toString(), command.getSub(), command.getMemeId(), command.getEmojiPackId(),
        command.getEmojiIllustrator(), command.getName(), command.getDescription(), now);
    try {
      dynamoDbClient.putItem(PutItemRequest.builder()
          .tableName(table)
          .item(CreateMemeEmojiItemMapper.toItem(draft))
          .conditionExpression(MemeEmojiDdbExpressions.conditionCreateDraft())
          .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateDraft())
          .build());
    } catch (ConditionalCheckFailedException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DRAFT_ALREADY_EXISTS);
    }
  }

  public void patchOwnerNickname(PatchMemeEmojiPackOwnerNicknameCommand command, Instant now) {
    requireText("ownerSub", command.getOwnerSub());
    requireText("ownerNickname", command.getOwnerNickname());
    if (now == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "now");
    }

    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryRequest.Builder request = QueryRequest.builder()
          .tableName(table)
          .indexName(MemeEmojiDdbSchema.OWNER_SUB_CREATED_AT_INDEX)
          .keyConditionExpression("#ownerSub = :ownerSub")
          .expressionAttributeNames(Map.of("#ownerSub", MemeEmojiDdbSchema.FIELD_OWNER_SUB))
          .expressionAttributeValues(Map.of(":ownerSub", AttributeValue.fromS(command.getOwnerSub())));
      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        request.exclusiveStartKey(lastEvaluatedKey);
      }
      QueryResponse page = dynamoDbClient.query(request.build());
      for (Map<String, AttributeValue> item : page.items()) {
        AttributeValue id = item.get(MemeEmojiDdbSchema.FIELD_ID);
        if (id != null && id.s() != null && !id.s().isBlank()) {
          updateOwnerNickname(id.s(), command.getOwnerNickname(), now);
        }
      }
      lastEvaluatedKey = page.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
  }

  public void submitFinals(SubmitMemeEmojiFinalsCommand command, Instant now) {
    validator.validateId(command.getId());
    requireText("emojiIllustrator", command.getEmojiIllustrator());
    if (command.getImageRefs() == null || command.getImageRefs().isEmpty()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "imageRefs");
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(MemeEmojiRepositorySupport.pk(command.getId()))
        .conditionExpression(
            "attribute_exists(#id) AND #emojiIllustrator = :emojiIllustrator"
                + " AND #status = :finalPending AND #isDeleted = :false"
                + " AND #requestLimit > :zero")
        .updateExpression(
            "SET #status = :finalSubmit, #finalStage = :finalStage, #memeEmojiImageRefs = :memeEmojiImageRefs"
                + ", #updatedAt = :updatedAt, #finalApprovedByAdmin = :false"
                + ", #finalApprovedByOwner = :false, #finalRejected = :false"
                + " REMOVE #reviewStage ADD #ver :one")
        .expressionAttributeNames(Map.ofEntries(
            Map.entry("#id", MemeEmojiDdbSchema.FIELD_ID),
            Map.entry("#emojiIllustrator", MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR),
            Map.entry("#status", MemeEmojiDdbSchema.FIELD_STATUS),
            Map.entry("#finalStage", MemeEmojiDdbSchema.FIELD_FINAL_STAGE),
            Map.entry("#isDeleted", MemeEmojiDdbSchema.FIELD_IS_DELETED),
            Map.entry("#requestLimit", MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT),
            Map.entry("#memeEmojiImageRefs", MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS),
            Map.entry("#updatedAt", MemeEmojiDdbSchema.FIELD_UPDATED_AT),
            Map.entry("#finalApprovedByAdmin", MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN),
            Map.entry("#finalApprovedByOwner", MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER),
            Map.entry("#finalRejected", MemeEmojiDdbSchema.FIELD_FINAL_REJECTED),
            Map.entry("#reviewStage", MemeEmojiDdbSchema.FIELD_REVIEW_STAGE),
            Map.entry("#ver", MemeEmojiDdbSchema.FIELD_VER)))
        .expressionAttributeValues(Map.ofEntries(
            Map.entry(":emojiIllustrator", AttributeValue.fromS(command.getEmojiIllustrator())),
            Map.entry(":finalPending", AttributeValue.fromS("FINAL_PENDING")),
            Map.entry(":false", AttributeValue.fromBool(false)),
            Map.entry(":zero", AttributeValue.fromN("0")),
            Map.entry(":finalSubmit", AttributeValue.fromS("FINAL_SUBMIT")),
            Map.entry(":finalStage", AttributeValue.fromS("FINAL_REVIEW")),
            Map.entry(":memeEmojiImageRefs", MemeEmojiItemMapper.imageRefsAttr(command.getImageRefs().stream()
                .map(image -> com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef.of(
                    image.getFileId(), image.getBucket(), image.getKey(), image.getContentType(), image.getSize(),
                    image.isPrimary(), image.getCreatedAt(), image.getUpdatedAt())).toList())),
            Map.entry(":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))),
            Map.entry(":one", AttributeValue.fromN("1"))))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException exception) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
  }

  private void updateOwnerNickname(String id, String ownerNickname, Instant now) {
    dynamoDbClient.updateItem(UpdateItemRequest.builder()
        .tableName(table)
        .key(MemeEmojiRepositorySupport.pk(id))
        .conditionExpression(MemeEmojiDdbExpressions.conditionExistId())
        .updateExpression("SET #ownerNickname = :ownerNickname, #updatedAt = :updatedAt")
        .expressionAttributeNames(Map.of(
            "#id", MemeEmojiDdbSchema.FIELD_ID,
            "#ownerNickname", MemeEmojiDdbSchema.FIELD_OWNER_NICKNAME,
            "#updatedAt", MemeEmojiDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":ownerNickname", AttributeValue.fromS(ownerNickname),
            ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build());
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
