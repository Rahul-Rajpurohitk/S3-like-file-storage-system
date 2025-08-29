package com.example.objstore.fileservice.repo;

import com.example.objstore.fileservice.entity.Bucket;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BucketRepo extends JpaRepository<Bucket, String> {}
