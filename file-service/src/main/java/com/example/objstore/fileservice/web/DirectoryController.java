package com.example.objstore.fileservice.web;

import com.example.objstore.fileservice.entity.NamespaceEntry;
import com.example.objstore.fileservice.service.FileService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DirectoryController {
  private final FileService svc;
  public DirectoryController(FileService svc){ this.svc = svc; }

  @PostMapping("/directories")
  public void createDir(@RequestParam String bucket, @RequestParam String path){ svc.createDirectory(bucket, path); }

  @GetMapping("/directories")
  public List<NamespaceEntry> list(@RequestParam String bucket, @RequestParam String path){ return svc.listDirectory(bucket, path); }
}
