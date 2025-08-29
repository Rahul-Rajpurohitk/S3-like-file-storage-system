package com.example.objstore.fileservice.lock;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.apache.curator.framework.recipes.locks.InterProcessMutex;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

@Component
public class LockManager implements InitializingBean, DisposableBean {
  private final CuratorFramework client;
  private final String lockRoot;

  public LockManager(@Value("${objstore.zookeeper.connectString}") String connect,
                     @Value("${objstore.zookeeper.lockRoot}") String lockRoot) {
    this.lockRoot = lockRoot;
    this.client = CuratorFrameworkFactory.newClient(connect, new ExponentialBackoffRetry(100, 5));
  }
  @Override public void afterPropertiesSet(){ client.start(); }
  @Override public void destroy(){ client.close(); }

  public <T> T withPathLock(String path, Callable<T> body) throws Exception {
    String lockPath = lockRoot + path;
    InterProcessMutex mtx = new InterProcessMutex(client, lockPath);
    if (!mtx.acquire(30, TimeUnit.SECONDS)) throw new IllegalStateException("lock timeout: " + path);
    try { return body.call(); } finally { mtx.release(); }
  }
}
