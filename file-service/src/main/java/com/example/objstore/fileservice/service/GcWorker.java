package com.example.objstore.fileservice.service;

import com.example.objstore.fileservice.repo.BlockLocationRepo;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GcWorker {
  private final BlockLocationRepo blRepo;
  public GcWorker(BlockLocationRepo blRepo){ this.blRepo = blRepo; }

  @Scheduled(fixedDelayString = "PT1M")
  @Transactional
  public void sweep() {
    blRepo.findAll().stream().filter(bl -> bl.getRefCount()==0).forEach(blRepo::delete);
  }
}
