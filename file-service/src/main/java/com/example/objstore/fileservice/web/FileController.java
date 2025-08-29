package com.example.objstore.fileservice.web;

import com.example.objstore.fileservice.service.FileService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class FileController {
  private final FileService svc;
  public FileController(FileService svc){ this.svc = svc; }

  @PostMapping(path="/files", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
  public void upload(@RequestParam String bucket, @RequestParam String key, @RequestPart("file") MultipartFile file) throws Exception {
    try (InputStream in = file.getInputStream()){ svc.createFile(bucket, key, in); }
  }

  // Supports Range header: bytes=start-end
  @GetMapping("/files")
  public ResponseEntity<Resource> read(@RequestParam String bucket, @RequestParam String key, HttpServletRequest req){
    String range = req.getHeader("Range");
    Long start = null, end = null;
    if (range != null){
      Pattern p = Pattern.compile("bytes=(\\d+)-(\\d+)?");
      Matcher m = p.matcher(range);
      if (m.matches()){
        start = Long.parseLong(m.group(1));
        if (m.group(2) != null) end = Long.parseLong(m.group(2));
      }
    }
    InputStream in = svc.readRange(bucket, key, start, end);
    HttpHeaders headers = new HttpHeaders();
    if (range != null){
      // Content-Range omitted exact total for brevity (requires metadata lookup)
      headers.add(HttpHeaders.ACCEPT_RANGES, "bytes");
      return new ResponseEntity<>(new InputStreamResource(in), headers, HttpStatus.PARTIAL_CONTENT);
    } else {
      return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(new InputStreamResource(in));
    }
  }

  @DeleteMapping("/files")
  public void delete(@RequestParam String bucket, @RequestParam String key) throws Exception { svc.deleteFile(bucket, key); }
}
