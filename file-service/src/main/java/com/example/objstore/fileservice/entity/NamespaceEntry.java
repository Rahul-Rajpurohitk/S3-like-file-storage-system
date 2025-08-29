package com.example.objstore.fileservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="namespace_entries")
public class NamespaceEntry {
  @Id private String path;
  @Column(nullable=false) private String bucket;
  @Column(nullable=false) private String name;
  private String parentPath;
  @Column(nullable=false) private String type; // FILE or DIRECTORY
  @Column(nullable=false) private Instant createdAt = Instant.now();
  @Column(nullable=false) private Instant updatedAt = Instant.now();
  public String getPath(){ return path; } public void setPath(String v){ this.path=v; }
  public String getBucket(){ return bucket; } public void setBucket(String v){ this.bucket=v; }
  public String getName(){ return name; } public void setName(String v){ this.name=v; }
  public String getParentPath(){ return parentPath; } public void setParentPath(String v){ this.parentPath=v; }
  public String getType(){ return type; } public void setType(String v){ this.type=v; }
  public Instant getCreatedAt(){ return createdAt; } public void setCreatedAt(Instant v){ this.createdAt=v; }
  public Instant getUpdatedAt(){ return updatedAt; } public void setUpdatedAt(Instant v){ this.updatedAt=v; }
}
