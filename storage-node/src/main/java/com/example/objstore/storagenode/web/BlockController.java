package com.example.objstore.storagenode.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

import java.io.*;
import java.nio.file.*;

@RestController
public class BlockController {
  private final Path root;
  public BlockController(@Value("${storage.root:./data/blocks}") String root) {
    this.root = Paths.get(root);
  }

  @PutMapping(path="/blocks/{hash}", consumes=MediaType.APPLICATION_OCTET_STREAM_VALUE)
  public void put(@PathVariable String hash, HttpServletRequest req) throws IOException {
    Files.createDirectories(root);
    try (InputStream in = req.getInputStream()) {
      Files.copy(in, root.resolve(hash), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  @GetMapping("/blocks/{hash}")
  public ResponseEntity<Resource> get(@PathVariable String hash) throws IOException {
    Path p = root.resolve(hash);
    if (!Files.exists(p)) return ResponseEntity.notFound().build();
    return ResponseEntity.ok(new InputStreamResource(Files.newInputStream(p)));
  }
}
