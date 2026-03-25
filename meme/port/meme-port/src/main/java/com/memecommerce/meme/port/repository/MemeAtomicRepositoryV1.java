package com.memecommerce.meme.port.repository;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;

public interface MemeAtomicRepositoryV1 {
  void create(Meme meme);
  Meme patch(PatchMemeCommand command);
  Meme softDelete(DeleteMemeCommand command);
  Meme restore(DeleteMemeCommand command);
}
