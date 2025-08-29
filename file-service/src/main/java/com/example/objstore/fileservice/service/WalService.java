package com.example.objstore.fileservice.service;

import com.example.objstore.fileservice.entity.WalEntry;
import com.example.objstore.fileservice.repo.WalRepo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class WalService {
  private final WalRepo walRepo;
  private final ObjectMapper om = new ObjectMapper();
  public WalService(WalRepo walRepo){ this.walRepo = walRepo; }

  public WalEntry logCreateFile(String path, List<String> blockHashes, Map<String,List<String>> locations) {
    Map<String,Object> payload = Map.of("blocks", blockHashes, "locations", locations);
    WalEntry entry = new WalEntry();
    entry.setOpType("CREATE_FILE"); entry.setPath(path);
    try { entry.setPayload(om.writeValueAsString(payload)); } catch(Exception e){ throw new RuntimeException(e); }
    return walRepo.save(entry);
  }
  public void markApplied(Long id){
    walRepo.findById(id).ifPresent(w -> { w.setStatus(WalEntry.WalStatus.APPLIED); walRepo.save(w); });
  }
}
