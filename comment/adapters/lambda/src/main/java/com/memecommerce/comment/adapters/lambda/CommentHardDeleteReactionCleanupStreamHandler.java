package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.comment.adapters.lambda.converter.CommentHardDeleteReactionCleanupStreamConverter;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CommentHardDeleteReactionCleanupStreamHandler
    implements RequestHandler<DynamodbEvent, Void> {

  private static final String ENV_QUEUE_URL = "COMMENT_REACTION_CLEANUP_QUEUE_URL";

  private final SqsEventPublisher publisher;
  private final String queueUrl;

  public CommentHardDeleteReactionCleanupStreamHandler() {
    this(
        new SqsEventPublisher(JsonMapperFactory.defaultMapper()),
        System.getenv(ENV_QUEUE_URL));
  }

  public CommentHardDeleteReactionCleanupStreamHandler(
      SqsEventPublisher publisher,
      String queueUrl) {
    this.publisher = Objects.requireNonNull(publisher);
    this.queueUrl = requireQueueUrl(queueUrl);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    List<String> commentIds =
        CommentHardDeleteReactionCleanupStreamConverter.extractDeletedCommentIds(event);

    for (String commentId : commentIds) {
      publisher.publish(queueUrl, Map.of("commentId", commentId));
    }

    return null;
  }

  private static String requireQueueUrl(String queueUrl) {
    if (queueUrl == null || queueUrl.isBlank()) {
      throw new IllegalArgumentException(ENV_QUEUE_URL + " 환경 변수가 필요합니다.");
    }
    return queueUrl;
  }
}
