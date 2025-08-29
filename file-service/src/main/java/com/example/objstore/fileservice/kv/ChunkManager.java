package com.example.objstore.fileservice.kv;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.*;

@Component
public class ChunkManager {
  private final StringRedisTemplate redis;
  private static final ObjectMapper om = new ObjectMapper();

  public ChunkManager(StringRedisTemplate redis) { this.redis = redis; }

  private String key(String blockHash){ return "block:"+blockHash; }

  public List<String> getReplicaNodes(String blockHash) {
    String json = redis.opsForValue().get(key(blockHash));
    if (json == null) return List.of();
    try { return om.readValue(json, new TypeReference<List<String>>(){}); }
    catch(Exception e){ throw new IllegalStateException(e); }
  }

  public void putReplicaNodes(String blockHash, List<String> nodes) {
    try {
      String json = om.writeValueAsString(nodes);
      redis.opsForValue().set(key(blockHash), json);
    } catch(Exception e){ throw new IllegalStateException(e); }
  }
}
