package com.example.objstore.fileservice.repo;

import com.example.objstore.fileservice.entity.FileMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileMetadataRepo extends JpaRepository<FileMetadata, String> {}
