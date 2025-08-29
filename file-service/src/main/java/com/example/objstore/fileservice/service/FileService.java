package com.example.objstore.fileservice.service;

import com.example.objstore.fileservice.entity.*;
import com.example.objstore.fileservice.kv.ChunkManager;
import com.example.objstore.fileservice.lock.LockManager;
import com.example.objstore.fileservice.net.StorageNodeClient;
import com.example.objstore.fileservice.repo.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HexFormat;

@Service
public class FileService {
  private final NamespaceRepo nsRepo;
  private final FileMetadataRepo fmRepo;
  private final BlockLocationRepo blRepo;
  private final BucketRepo bucketRepo;
  private final LockManager lockManager;
  private final ChunkManager chunkManager;
  private final StorageNodeClient storageClient;
  private final WalService wal;
  private final int blockSize;
  private final BlockCache cache;

  public FileService(NamespaceRepo ns, FileMetadataRepo fm, BlockLocationRepo bl, BucketRepo bucketRepo,
                     LockManager lockManager, ChunkManager chunkManager, StorageNodeClient storageClient,
                     WalService wal, BlockCache cache,
                     @Value("${objstore.chunk.size-bytes}") int blockSize) {
    this.nsRepo = ns; this.fmRepo = fm; this.blRepo = bl; this.bucketRepo = bucketRepo;
    this.lockManager = lockManager; this.chunkManager = chunkManager; this.storageClient = storageClient;
    this.wal = wal; this.blockSize = blockSize; this.cache = cache;
  }

  public static String sha256(byte[] data){
    try { var md = MessageDigest.getInstance("SHA-256"); return HexFormat.of().formatHex(md.digest(data)); }
    catch(Exception e){ throw new IllegalStateException(e); }
  }

  public record FileChunk(String hash, byte[] bytes){}

  private List<FileChunk> chunk(InputStream in) throws IOException {
    List<FileChunk> chunks = new ArrayList<>();
    byte[] buf = in.readNBytes(blockSize);
    while (buf.length > 0) {
      String h = sha256(buf);
      chunks.add(new FileChunk(h, buf));
      buf = in.readNBytes(blockSize);
    }
    return chunks;
  }

  // -------- Buckets --------
  public void createBucket(String name){
    if (bucketRepo.existsById(name)) return;
    Bucket b = new Bucket(); b.setName(name);
    bucketRepo.save(b);
    // create root dir entry for bucket
    NamespaceEntry dir = new NamespaceEntry();
    dir.setBucket(name); dir.setPath("/" + name); dir.setName(name);
    dir.setParentPath(null); dir.setType("DIRECTORY");
    dir.setCreatedAt(Instant.now()); dir.setUpdatedAt(Instant.now());
    nsRepo.save(dir);
  }

  public List<Bucket> listBuckets(){ return bucketRepo.findAll(); }

  public void deleteBucket(String name){
    // only delete if empty (only root remains)
    List<NamespaceEntry> rootKids = nsRepo.findByBucketAndParentPath(name, "/" + name);
    if (!rootKids.isEmpty()) throw new IllegalStateException("bucket not empty");
    bucketRepo.deleteById(name);
    nsRepo.deleteById("/" + name);
  }

  // -------- Directories --------
  @Transactional
  public void createDirectory(String bucket, String keyPath){
    if (!bucketRepo.existsById(bucket)) throw new IllegalArgumentException("bucket not found");
    String norm = normalizeDir(keyPath);
    String parent = parentPath(bucket, norm);
    lockAndRun(parent, () -> {
      String abs = absolutePath(bucket, norm);
      if (nsRepo.existsByBucketAndPath(bucket, abs)) throw new IllegalArgumentException("exists");
      NamespaceEntry dir = new NamespaceEntry();
      dir.setBucket(bucket); dir.setPath(abs); dir.setName(lastSegment(norm));
      dir.setParentPath(parent); dir.setType("DIRECTORY");
      dir.setCreatedAt(Instant.now()); dir.setUpdatedAt(Instant.now());
      nsRepo.save(dir);
      return null;
    });
  }

  public List<NamespaceEntry> listDirectory(String bucket, String path){
    String abs = absolutePath(bucket, normalizeDir(path));
    return nsRepo.findByBucketAndParentPath(bucket, abs);
  }

  // -------- Files --------
  public void createFile(String bucket, String key, InputStream in) throws Exception {
    if (!bucketRepo.existsById(bucket)) throw new IllegalArgumentException("bucket not found");
    String norm = normalizeFile(key);
    String parent = parentPath(bucket, norm);
    List<FileChunk> chunks = chunk(in);
    List<String> blockHashes = chunks.stream().map(FileChunk::hash).toList();

    WalEntry walEntry = wal.logCreateFile(absolutePath(bucket, norm), blockHashes, Map.of());

    Map<String,List<String>> locations = new ConcurrentHashMap<>();
    chunks.parallelStream().forEach(c -> {
      List<String> nodes = storageClient.replicateBlock(c.hash(), c.bytes());
      locations.put(c.hash(), nodes);
      // warm L1 cache
      cache.put(c.hash(), c.bytes());
    });

    locations.forEach((hash, nodes) -> {
      chunkManager.putReplicaNodes(hash, nodes);
      blRepo.findById(hash).ifPresentOrElse(bl -> {
        bl.setRefCount(bl.getRefCount()+1); bl.setReplicaNodes(nodes); bl.setLastUsedAt(Instant.now()); blRepo.save(bl);
      }, () -> {
        BlockLocation bl = new BlockLocation();
        bl.setBlockHash(hash); bl.setReplicaNodes(nodes); bl.setRefCount(1); blRepo.save(bl);
      });
    });

    lockAndRun(parent, () -> {
      String abs = absolutePath(bucket, norm);
      if (nsRepo.existsByBucketAndPath(bucket, abs)) throw new IllegalArgumentException("file exists");
      NamespaceEntry file = new NamespaceEntry();
      file.setBucket(bucket); file.setPath(abs); file.setName(lastSegment(norm));
      file.setParentPath(parent); file.setType("FILE");
      file.setCreatedAt(Instant.now()); file.setUpdatedAt(Instant.now());
      nsRepo.save(file);

      FileMetadata fm = new FileMetadata();
      fm.setPath(abs);
      fm.setBlockSize(blockSize);
      fm.setBlockCount(blockHashes.size());
      fm.setSizeBytes(chunks.stream().mapToLong(ch -> ch.bytes().length).sum());
      fm.setBlockHashes(blockHashes);
      fmRepo.save(fm);
      return null;
    });

    wal.markApplied(walEntry.getId());
  }

  public InputStream readRange(String bucket, String key, Long startOpt, Long endOpt) {
    String abs = absolutePath(bucket, normalizeFile(key));
    FileMetadata fm = fmRepo.findById(abs).orElseThrow();
    long fileSize = fm.getSizeBytes();
    long start = startOpt==null? 0 : Math.max(0, startOpt);
    long end = endOpt==null? (fileSize-1) : Math.min(fileSize-1, endOpt);
    if (end < start) end = start;

    int bs = fm.getBlockSize();
    List<String> blocks = fm.getBlockHashes();

    int startBlock = (int)(start / bs);
    int endBlock = (int)(end / bs);
    ByteArrayOutputStream baos = new ByteArrayOutputStream();

    for (int i=startBlock; i<=endBlock && i<blocks.size(); i++){
      String h = blocks.get(i);
      byte[] bytes = cache.get(h);
      if (bytes == null){
        List<String> nodes = Optional.ofNullable(chunkManager.getReplicaNodes(h)).filter(l -> !l.isEmpty())
                                     .orElseThrow(() -> new IllegalStateException("no replicas for "+h));
        bytes = storageClient.fetchBlock(nodes, h);
        cache.put(h, bytes);
      }
      baos.write(bytes, 0, bytes.length);
    }
    byte[] all = baos.toByteArray();
    int from = (int)(start - (long)startBlock*bs);
    int to = (int)(from + (end - start + 1));
    if (to > all.length) to = all.length;
    return new ByteArrayInputStream(Arrays.copyOfRange(all, from, to));
  }

  @Transactional
  public void deleteFile(String bucket, String key) throws Exception {
    String norm = normalizeFile(key);
    String parent = parentPath(bucket, norm);
    lockAndRun(parent, () -> {
      String abs = absolutePath(bucket, norm);
      FileMetadata fm = fmRepo.findById(abs).orElseThrow();
      fm.getBlockHashes().forEach(h -> blRepo.findById(h).ifPresent(bl -> { bl.setRefCount(Math.max(0, bl.getRefCount()-1)); blRepo.save(bl);} ));
      fmRepo.deleteById(abs);
      nsRepo.deleteById(abs);
      return null;
    });
  }

  private <T> T lockAndRun(String path, Callable<T> body) {
    try { return lockManager.withPathLock(path, body); }
    catch(Exception e){ throw new RuntimeException(e); }
  }

  // path helpers
  private static String normalizeDir(String p){ String s = p==null? "/" : p.trim(); if (!s.endsWith("/")) s = s + "/"; if (!s.startsWith("/")) s="/"+s; return s; }
  private static String normalizeFile(String p){ String s = p==null? "" : p.trim(); if (s.endsWith("/")) s = s.substring(0, s.length()-1); if (!s.startsWith("/")) s="/"+s; return s; }
  private static String lastSegment(String p){ if (p.endsWith("/")) p=p.substring(0,p.length()-1); int i=p.lastIndexOf('/'); return i<0? p : p.substring(i+1); }
  private static String absolutePath(String bucket, String key){ return "/" + bucket + key; }
  private static String parentPath(String bucket, String key){
    int i = key.endsWith("/")? key.substring(0, key.length()-1).lastIndexOf('/'): key.lastIndexOf('/');
    String parentKey = i<=0? "/" : key.substring(0, i+1);
    return absolutePath(bucket, normalizeDir(parentKey));
  }
}
