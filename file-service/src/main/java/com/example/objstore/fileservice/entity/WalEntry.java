package com.example.objstore.fileservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="wal_entries")
public class WalEntry {
  public enum WalStatus { PENDING, APPLIED, ROLLED_BACK }

  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private String opType;
  private String path;
  @Column(columnDefinition="jsonb", nullable=false) private String payload;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private WalStatus status = WalStatus.PENDING;
  @Column(nullable=false) private Instant createdAt = Instant.now();

  public Long getId(){ return id; } public void setId(Long v){ this.id=v; }
  public String getOpType(){ return opType; } public void setOpType(String v){ this.opType=v; }
  public String getPath(){ return path; } public void setPath(String v){ this.path=v; }
  public String getPayload(){ return payload; } public void setPayload(String v){ this.payload=v; }
  public WalStatus getStatus(){ return status; } public void setStatus(WalStatus v){ this.status=v; }
  public Instant getCreatedAt(){ return createdAt; } public void setCreatedAt(Instant v){ this.createdAt=v; }
}
