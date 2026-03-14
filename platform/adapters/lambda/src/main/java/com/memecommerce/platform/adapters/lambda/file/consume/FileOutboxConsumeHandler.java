package com.memecommerce.platform.adapters.lambda.file.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.platform.wiring.PlatformWiring;

public class FileOutboxConsumeHandler implements RequestHandler<DynamodbEvent, Void> {
  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService
      = PlatformWiring.fileOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context){
    fileOutboxProcessorService.consume();
    return null;
  }
}
