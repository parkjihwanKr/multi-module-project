package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiCatalogOutboxPutMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiTxnRequestMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.PatchMemeEmojiPackTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class MemeEmojiTxnRepositoryImplV1 implements MemeEmojiTxnRepositoryV1 {

  private static final Logger log = LoggerFactory.getLogger(MemeEmojiTxnRepositoryImplV1.class);

  private final DynamoDbClient dynamoDbClient;
  private final String memeEmojiTable;
  private final String commerceCatalogOutboxTable;
  private final MemeEmojiValidator validator;

  public MemeEmojiTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String memeEmojiTable,
      String commerceCatalogOutboxTable,
      MemeEmojiValidator validator
  ) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.memeEmojiTable = MemeEmojiRepositorySupport.requireTable(memeEmojiTable);
    this.commerceCatalogOutboxTable =
        MemeEmojiRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = validator;
  }

  @Override
  public void createDraft(
      MemeEmojiPack memeEmojiPack, String catalogOutboxId, String catalogPayloadToJson) {
    validator.validateCreate(memeEmojiPack, catalogOutboxId, catalogPayloadToJson);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().put(
                      MemeEmojiTxnRequestMapper.buildCreateMemeEmojiPut(
                          memeEmojiTable, memeEmojiPack)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildCreateMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          catalogOutboxId,
                          memeEmojiPack.getId(),
                          catalogPayloadToJson,
                          memeEmojiPack.getCreatedAt())
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DYNAMODB_PROCESSING_FAILED);
    }
  }

  @Override
  public PatchMemeEmojiPackTxnResult patch(PatchMemeEmojiTxnCommand command, Instant now) {
    validator.validatePatch(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(
                      MemeEmojiTxnRequestMapper.buildPatchMemeEmojiUpdate(memeEmojiTable, command, now)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildPatchMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          command.getCatalogOutboxId(),
                          command.getId(),
                          command.getCatalogPayloadToJson(),
                          now)
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

    return PatchMemeEmojiPackTxnResult.of(
        command.getId(), command.getOwnerSub(), command.getName(), command.getDescription(),
        command.getDetails(), command.getTags(), command.getPrice(),
        command.getSaleStartAt(), command.getSaleEndAt(), command.getSearchable(),
        MemeEmojiPackStatus.REVIEW_PENDING, now);
  }

  @Override
  public ApproveMemeEmojiTxnResult approveDraft(
      ApproveMemeEmojiDraftTxnCommand command, Instant now) {
    validator.validateApproveDraft(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(
                      MemeEmojiTxnRequestMapper.buildApproveMemeEmojiDraftUpdate(
                          memeEmojiTable, command, now)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildDraftApprovedMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          command.getCatalogOutboxId(),
                          command.getId(),
                          command.getCatalogPayloadToJson(),
                          now)
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      log.error(
          "밈모지 초안 승인 트랜잭션이 취소되었습니다. id={}, actor={}, fromStatus={}, toStatus={}, cancellationReasons={}",
          command.getId(),
          command.getActor(),
          command.getFromStatus(),
          command.getToStatus(),
          tce.cancellationReasons());
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

    return ApproveMemeEmojiTxnResult.of(
        command.getId(),
        command.getOwnerSub(),
        command.getToStatus(),
        command.getName(),
        now);
  }

  @Override
  public RejectMemeEmojiTxnResult rejectDraft(
      RejectMemeEmojiDraftTxnCommand command, Instant now) {
    validator.validateRejectTxn(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(
                      MemeEmojiTxnRequestMapper.buildRejectMemeEmojiDraftUpdate(
                          memeEmojiTable, command, now)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildDraftRejectedMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          command.getCatalogOutboxId(),
                          command.getId(),
                          command.getCatalogPayloadToJson(),
                          now)
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

    return RejectMemeEmojiTxnResult.of(
        command.getId(),
        command.getOwnerSub(),
        MemeEmojiPackStatus.DRAFT_REJECTED,
        command.getReason(),
        command.getReasonDetails(),
        command.getName(),
        now);
  }

  @Override
  public ApproveMemeEmojiTxnResult approveFinal(
      ApproveMemeEmojiFinalTxnCommand command, Instant now) {
    validator.validateApproveFinalTxn(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(
                      MemeEmojiTxnRequestMapper.buildApproveMemeEmojiFinalUpdate(
                          memeEmojiTable, command, now)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildFinalsApprovedMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          command.getCatalogOutboxId(),
                          command.getId(),
                          command.getCatalogPayloadToJson(),
                          now)
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

    return ApproveMemeEmojiTxnResult.of(
        command.getId(),
        command.getOwnerSub(),
        command.getToStatus(),
        command.getName(),
        now);
  }

  @Override
  public RejectMemeEmojiTxnResult rejectFinal(
      RejectMemeEmojiFinalTxnCommand command, Instant now) {
    validator.validateRejectFinalTxn(command, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(
                      MemeEmojiTxnRequestMapper.buildRejectMemeEmojiFinalUpdate(
                          memeEmojiTable, command, now)).build(),
                  TransactWriteItem.builder().put(
                      MemeEmojiCatalogOutboxPutMapper.buildFinalsRejectedMemeEmojiOutboxPut(
                          commerceCatalogOutboxTable,
                          command.getCatalogOutboxId(),
                          command.getId(),
                          command.getCatalogPayloadToJson(),
                          now)
                  ).build())
              .build());
    } catch (TransactionCanceledException tce) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

    return RejectMemeEmojiTxnResult.of(
        command.getId(),
        command.getOwnerSub(),
        MemeEmojiPackStatus.FINAL_REJECTED,
        command.getReason(),
        command.getReasonDetails(),
        command.getName(),
        now);
  }
}
