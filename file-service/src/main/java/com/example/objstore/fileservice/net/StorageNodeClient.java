package com.example.objstore.fileservice.net;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class StorageNodeClient {
  private final RestClient rest;
  private final List<String> storageNodes;
  private final int factor, quorum;
  private final HealthRegistry health;

  public StorageNodeClient(@Value("${objstore.storageNodes}") List<String> nodes,
                           @Value("${objstore.replication.factor}") int factor,
                           @Value("${objstore.replication.quorum}") int quorum,
                           HealthRegistry health) {
    this.storageNodes = new ArrayList<>(nodes);
    this.factor = factor; this.quorum = quorum; this.health = health;
    this.rest = RestClient.builder()
        .requestFactory(new SimpleClientHttpRequestFactory() {{
          setConnectTimeout(Duration.ofSeconds(3));
          setReadTimeout(Duration.ofSeconds(20));
        }})
        .build();
  }

  public List<String> replicateBlock(String blockHash, byte[] bytes) {
    // pick healthiest 'factor' nodes
    storageNodes.forEach(health::probe);
    List<String> chosen = new ArrayList<>(storageNodes);
    chosen.sort(Comparator.comparingDouble((String n) -> health.get(n).ewmaLatencyMs)
                 .thenComparingInt(n -> health.get(n).recentErrors));
    chosen = chosen.subList(0, Math.min(factor, chosen.size()));

    AtomicInteger acks = new AtomicInteger(0);
    List<String> acked = Collections.synchronizedList(new ArrayList<>());
    chosen.parallelStream().forEach(node -> {
      try {
        rest.put().uri(node + "/blocks/" + blockHash)
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(bytes).retrieve().toBodilessEntity();
        acked.add(node);
        acks.incrementAndGet();
      } catch (Exception ignored) {}
    });
    if (acks.get() < quorum) throw new IllegalStateException("replication quorum not met: "+acks.get()+"/"+quorum);
    return acked;
  }

  public byte[] fetchBlock(List<String> candidates, String blockHash) {
    // order by health
    candidates.forEach(health::probe);
    List<String> ordered = new ArrayList<>(candidates);
    ordered.sort(Comparator.comparingDouble((String n) -> health.get(n).ewmaLatencyMs)
                 .thenComparingInt(n -> health.get(n).recentErrors));
    for (String node : ordered) {
      try {
        return rest.get().uri(node + "/blocks/" + blockHash)
            .retrieve().body(byte[].class);
      } catch(Exception ignore) { /* try next */ }
    }
    throw new IllegalStateException("no healthy replicas for " + blockHash);
  }
}
