package com.memecommerce.file.adapters.lambda.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.file.adapters.lambda.converter.FileOutboxStreamCommandConverter;
import com.memecommerce.file.port.service.FileEventApplicationServiceV1;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.wiring.FileWiring;

public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final FileEventApplicationServiceV1 fileEventApplicationService =
      FileWiring.fileEventApplicationService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    PublishFileOutboxToQueueCommand cmd = FileOutboxStreamCommandConverter.toCommand(event);
    fileEventApplicationService.publishCleanupOutbox(cmd);
    return null;
  }
}
