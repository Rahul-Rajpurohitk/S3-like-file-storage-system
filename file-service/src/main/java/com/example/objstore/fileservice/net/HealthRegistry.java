package com.example.objstore.fileservice.net;

import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class HealthRegistry {
  public static class Stats {
    volatile double ewmaLatencyMs = 50.0;
    volatile int recentErrors = 0;
    volatile long lastOk = 0;
  }

  private final Map<String, Stats> map = new ConcurrentHashMap<>();
  private final RestClient rest = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory() {{
    setConnectTimeout(Duration.ofSeconds(2));
    setReadTimeout(Duration.ofSeconds(5));
  }}).build();

  public Stats get(String node){ return map.computeIfAbsent(node, k -> new Stats()); }

  public void probe(String node){
    long t0 = System.nanoTime();
    try {
      ResponseEntity<String> resp = rest.get().uri(node + "/actuator/health").retrieve().toEntity(String.class);
      long ms = (System.nanoTime()-t0)/1_000_000;
      Stats s = get(node);
      s.ewmaLatencyMs = 0.8*s.ewmaLatencyMs + 0.2*ms;
      if (resp.getStatusCode().is2xxSuccessful()) {
        s.recentErrors = Math.max(0, s.recentErrors-1);
        s.lastOk = System.currentTimeMillis();
      } else {
        s.recentErrors = Math.min(10, s.recentErrors+1);
      }
    } catch(Exception e){
      Stats s = get(node);
      s.recentErrors = Math.min(10, s.recentErrors+1);
    }
  }

  public Optional<String> bestNode(List<String> candidates){
    return candidates.stream()
        .sorted(Comparator.comparingDouble((String n) -> get(n).ewmaLatencyMs)
           .thenComparingInt(n -> get(n).recentErrors))
        .findFirst();
  }
}
