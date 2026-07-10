package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.command.CreateFileCommand;

public interface FileCommandServiceV1 {
  void create(CreateFileCommand command);
}
