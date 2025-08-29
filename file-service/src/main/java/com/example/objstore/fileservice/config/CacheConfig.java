package com.example.objstore.fileservice.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

import java.util.concurrent.TimeUnit;

@Configuration
public class CacheConfig {

  @Bean
  public CacheManager cacheManager(@Value("${objstore.cache.blocks.maxEntries:256}") int maxEntries,
                                   @Value("${objstore.cache.blocks.expireAfterAccessSec:120}") long expire) {
    Caffeine<Object,Object> spec = Caffeine.newBuilder()
        .maximumSize(maxEntries)
        .expireAfterAccess(expire, TimeUnit.SECONDS);
    CaffeineCacheManager mgr = new CaffeineCacheManager("blocks");
    mgr.setCaffeine(spec);
    return mgr;
  }
}
