package com.example.objstore.fileservice.repo;

import com.example.objstore.fileservice.entity.NamespaceEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface NamespaceRepo extends JpaRepository<NamespaceEntry, String> {
  List<NamespaceEntry> findByBucketAndParentPath(String bucket, String parentPath);
  boolean existsByBucketAndPath(String bucket, String path);
}
