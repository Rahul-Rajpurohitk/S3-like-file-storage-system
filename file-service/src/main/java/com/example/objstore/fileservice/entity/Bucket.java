package com.example.objstore.fileservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="buckets")
public class Bucket {
  @Id
  private String name;
  @Column(nullable=false) private Instant createdAt = Instant.now();
  public String getName(){ return name; }
  public void setName(String name){ this.name = name; }
  public Instant getCreatedAt(){ return createdAt; }
  public void setCreatedAt(Instant createdAt){ this.createdAt = createdAt; }
}
