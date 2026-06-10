package com.memecommerce.commerce.catalog.infra.service;

import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogAtomicRepositoryV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogCommandServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogCommandServiceImplV1 implements CommerceCatalogCommandServiceV1 {

  private final CommerceCatalogAtomicRepositoryV1 atomicRepository;

  @Override
  public void create(CommerceCatalogCommand command){
    atomicRepository.create(command);
  }

  @Override
  public void update(CommerceCatalogCommand command){
    atomicRepository.update(command);
  }

  @Override
  public void approve(CommerceCatalogCommand command){
    atomicRepository.approve(command);
  }

  @Override
  public void reject(CommerceCatalogCommand command){
    atomicRepository.reject(command);
  }

  @Override
  public void delete(CommerceCatalogCommand command){
    atomicRepository.delete(command);
  }

  @Override
  public void restore(CommerceCatalogCommand command) {
    atomicRepository.restore(command);
  }
}
