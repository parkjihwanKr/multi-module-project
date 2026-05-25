package com.memecommerce.reaction.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.reaction.adapters.lambda.converter.CommentReactionCleanupConsumeConverter;
import com.memecommerce.reaction.port.app.ReactionCleanupApplicationServiceV1;
import com.memecommerce.reaction.port.usecase.sqs.event.CommentReactionCleanupQueueMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CommentReactionCleanupConsumerHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final ReactionCleanupApplicationServiceV1 reactionCleanupApplicationService;

  public CommentReactionCleanupConsumerHandler() {
    this(PlatformWiring.reactionCleanupApplicationService());
  }

  public CommentReactionCleanupConsumerHandler(
      ReactionCleanupApplicationServiceV1 reactionCleanupApplicationService) {
    this.reactionCleanupApplicationService =
        Objects.requireNonNull(reactionCleanupApplicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      new SQSBatchResponse(List.of());


    List<BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        CommentReactionCleanupQueueMessage message =
            CommentReactionCleanupConsumeConverter.toMessage(record);
        reactionCleanupApplicationService.cleanupCommentReactions(message);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        context.getLogger().log(
            "FAILED messageId=" + record.getMessageId() + " err=" + e.getMessage());
      }
    }

    return new SQSBatchResponse(failures);
  }
}
