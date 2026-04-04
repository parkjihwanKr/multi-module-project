package com.memecommerce.meme.port.service;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.usecase.command.CreateMemeCommand;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;

public interface MemeCommandServiceV1 {
  Meme create(CreateMemeCommand command);
  Meme patch(PatchMemeCommand command);
  Meme softDeleteOrRestore(DeleteMemeCommand command);
}
