package com.example.objstore.fileservice.service;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

@Component
public class BlockCache {
  private final Cache cache;
  public BlockCache(CacheManager mgr){
    this.cache = mgr.getCache("blocks");
  }
  public byte[] get(String hash){
    Cache.ValueWrapper v = cache.get(hash);
    return v==null? null : (byte[]) v.get();
  }
  public void put(String hash, byte[] bytes){
    cache.put(hash, bytes);
  }
}
