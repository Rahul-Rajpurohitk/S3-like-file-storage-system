package com.example.objstore.fileservice.repo;

import com.example.objstore.fileservice.entity.BlockLocation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockLocationRepo extends JpaRepository<BlockLocation, String> {}
