package com.memecommerce.file.infra.service;

import com.memecommerce.file.port.service.FileCommandServiceV1;
import com.memecommerce.file.port.usecase.command.CreateFileCommand;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileCommandServiceImplV1 implements FileCommandServiceV1 {
  private final Clock clock;
  // private final FileOutboxRepositoryV1 outboxRepository;

  @Override
  public void create(CreateFileCommand command){
    // outboxRepository.create(command, Instant.now(clock));
  }
}
