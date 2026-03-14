package com.memecommerce.platform.adapters.lambda.file.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.adapters.lambda.file.converter.FileOutboxStreamCommandConverter;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.platform.wiring.PlatformWiring;

public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService =
      PlatformWiring.fileOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    PublishFileOutboxToQueueCommand cmd = FileOutboxStreamCommandConverter.toCommand(event);
    fileOutboxProcessorService.stream(cmd);
    return null;
  }
}
