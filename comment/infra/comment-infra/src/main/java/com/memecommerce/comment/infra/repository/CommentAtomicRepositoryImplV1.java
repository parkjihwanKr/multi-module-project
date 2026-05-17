package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.constant.CommentDdbConstants;
import com.memecommerce.comment.infra.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import com.memecommerce.comment.port.usecase.command.IncreaseReplyCountCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class CommentAtomicRepositoryImplV1 implements CommentAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentValidator validator;

  public CommentAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CommentValidator validator) {
    // 1) DynamoDB Client와 테이블명 검증
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);

    // 2) 댓글 원자 처리 Repository 검증기 주입
    this.validator = validator;
  }

  @Override
  public void create(Comment comment) {
    // 1) 댓글 생성 도메인 검증
    validator.validateCreate(comment);

    // 2) 동일 아이디가 없을 때만 댓글 생성 요청 구성
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(CommentItemMapper.toItem(comment))
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID))
        .build();

    try {
      // 3) 댓글 생성
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 이미 존재하는 댓글이면 충돌 예외 반환
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void deleteById(String id) {
    // 1) 댓글 아이디 검증
    validator.validateId(id);

    // 2) PK 기준 삭제 요청 구성
    DeleteItemRequest request = DeleteItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(id))
        .build();

    // 3) 댓글 물리 삭제
    dynamoDbClient.deleteItem(request);
  }

  @Override
  public void softDelete(SoftDeleteCommentCommand command, Instant now) {
    // 1) 댓글 softDelete Command 검증
    validator.validateSoftDelete(command, now);

    // 2) 댓글이 존재할 때만 content/updatedAt/ver를 갱신하는 요청 구성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbConstants.SOFT_DELETE)
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID,
                CommentDdbConstants.NAME_CONTENT, CommentDdbConstants.FIELD_CONTENT,
                CommentDdbConstants.NAME_UPDATED_AT, CommentDdbConstants.FIELD_UPDATED_AT,
                CommentDdbConstants.NAME_VER, CommentDdbConstants.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbConstants.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
                CommentDdbConstants.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbConstants.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbConstants.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();

    try {
      // 3) 댓글 softDelete 처리
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 삭제 대상 댓글이 없으면 NotFound 예외 반환
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public Comment patch(PatchCommentCommand command, Instant now) {
    // 1) 댓글 수정 Command 검증
    validator.validatePatch(command, now);

    // 2) 댓글이 존재할 때만 content/updatedAt/ver를 갱신하는 요청 구성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbConstants.PATCH)
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID,
                CommentDdbConstants.NAME_CONTENT, CommentDdbConstants.FIELD_CONTENT,
                CommentDdbConstants.NAME_UPDATED_AT, CommentDdbConstants.FIELD_UPDATED_AT,
                CommentDdbConstants.NAME_VER, CommentDdbConstants.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbConstants.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
                CommentDdbConstants.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbConstants.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbConstants.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 댓글 수정 후 최신 item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) DynamoDB item을 Comment 도메인 객체로 변환
      return CommentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 5) 수정 대상 댓글이 없으면 NotFound 예외 반환
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void createReply(Comment reply) {
    // 1) 답글 생성 도메인 검증
    validator.validateCreate(reply);

    // 2) 동일 아이디가 없을 때만 답글 생성 요청 구성
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(CommentItemMapper.toItem(reply))
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID))
        .build();

    try {
      // 3) 답글 생성
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 이미 존재하는 답글이면 충돌 예외 반환
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void increaseReplyCount(IncreaseReplyCountCommand command, Instant now) {
    // 1) 답글 수 증가 Command 검증
    validator.validateIncreaseReplyCount(command, now);

    // 2) 댓글이 존재할 때만 replyCount/updatedAt/ver를 원자적으로 갱신하는 요청 구성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getCommentId()))
        .updateExpression(CommentDdbConstants.INCREASE_REPLY_COUNT)
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID,
                CommentDdbConstants.NAME_REPLY_COUNT, CommentDdbConstants.FIELD_REPLY_COUNT,
                CommentDdbConstants.NAME_UPDATED_AT, CommentDdbConstants.FIELD_UPDATED_AT,
                CommentDdbConstants.NAME_VER, CommentDdbConstants.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbConstants.VALUE_REPLY_COUNT_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbConstants.VALUE_REPLY_COUNT_INCREMENT,
                CommentItemMapper.longAttr((long) command.getIncrement()),
                CommentDdbConstants.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbConstants.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbConstants.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();

    try {
      // 3) 부모 댓글의 답글 수 증가
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      // 4) 대상 댓글이 없으면 NotFound 예외 반환
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public Comment patchReply(PatchReplyCommand command, Instant now) {
    // 1) 답글 수정 Command 검증
    validator.validatePatchReply(command, now);

    // 2) 답글이 존재할 때만 content/updatedAt/ver를 갱신하는 요청 구성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbConstants.PATCH)
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(
                CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID,
                CommentDdbConstants.NAME_CONTENT, CommentDdbConstants.FIELD_CONTENT,
                CommentDdbConstants.NAME_UPDATED_AT, CommentDdbConstants.FIELD_UPDATED_AT,
                CommentDdbConstants.NAME_VER, CommentDdbConstants.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbConstants.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
                CommentDdbConstants.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbConstants.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbConstants.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 답글 수정 후 최신 item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) DynamoDB item을 Comment 도메인 객체로 변환
      return CommentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 5) 수정 대상 답글이 없으면 NotFound 예외 반환
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }
  }
}