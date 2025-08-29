package com.example.objstore.fileservice.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import com.example.objstore.fileservice.util.StringListJsonConverter;

@Entity @Table(name="block_locations")
public class BlockLocation {
  @Id private String blockHash;
  @Convert(converter=StringListJsonConverter.class)
  @Column(columnDefinition="jsonb", nullable=false)
  private List<String> replicaNodes = new ArrayList<>();
  @Column(nullable=false) private long refCount;
  @Column(nullable=false) private Instant lastUsedAt = Instant.now();
  public String getBlockHash(){ return blockHash; } public void setBlockHash(String v){ this.blockHash=v; }
  public List<String> getReplicaNodes(){ return replicaNodes; } public void setReplicaNodes(List<String> v){ this.replicaNodes=v; }
  public long getRefCount(){ return refCount; } public void setRefCount(long v){ this.refCount=v; }
  public Instant getLastUsedAt(){ return lastUsedAt; } public void setLastUsedAt(Instant v){ this.lastUsedAt=v; }
}
