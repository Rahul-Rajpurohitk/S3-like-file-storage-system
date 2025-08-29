package com.example.objstore.fileservice.entity;

import jakarta.persistence.*;
import java.util.*;
import com.example.objstore.fileservice.util.StringListJsonConverter;

@Entity @Table(name="file_metadata")
public class FileMetadata {
  @Id private String path;
  @Column(nullable=false) private long sizeBytes;
  @Column(nullable=false) private int blockCount;
  @Column(nullable=false) private int blockSize;
  @Convert(converter=StringListJsonConverter.class)
  @Column(columnDefinition="jsonb", nullable=false)
  private List<String> blockHashes = new ArrayList<>();

  public String getPath(){ return path; } public void setPath(String v){ this.path=v; }
  public long getSizeBytes(){ return sizeBytes; } public void setSizeBytes(long v){ this.sizeBytes=v; }
  public int getBlockCount(){ return blockCount; } public void setBlockCount(int v){ this.blockCount=v; }
  public int getBlockSize(){ return blockSize; } public void setBlockSize(int v){ this.blockSize=v; }
  public List<String> getBlockHashes(){ return blockHashes; } public void setBlockHashes(List<String> v){ this.blockHashes=v; }
}
