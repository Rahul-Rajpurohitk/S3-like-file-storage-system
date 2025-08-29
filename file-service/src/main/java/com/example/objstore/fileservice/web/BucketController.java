package com.example.objstore.fileservice.web;

import com.example.objstore.fileservice.entity.Bucket;
import com.example.objstore.fileservice.service.FileService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BucketController {
  private final FileService svc;
  public BucketController(FileService svc){ this.svc = svc; }

  @PostMapping("/buckets")
  public void create(@RequestParam String name){ svc.createBucket(name); }

  @GetMapping("/buckets")
  public List<Bucket> list(){ return svc.listBuckets(); }

  @DeleteMapping("/buckets")
  public void delete(@RequestParam String name){ svc.deleteBucket(name); }
}
