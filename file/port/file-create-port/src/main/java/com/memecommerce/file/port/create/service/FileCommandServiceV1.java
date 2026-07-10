package com.memecommerce.file.port.create.service;

import com.memecommerce.file.port.create.usecase.command.CreateFileCommand;

public interface FileCommandServiceV1 {
  String create(CreateFileCommand command);
}
