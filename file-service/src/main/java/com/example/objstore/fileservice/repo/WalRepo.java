package com.example.objstore.fileservice.repo;

import com.example.objstore.fileservice.entity.WalEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalRepo extends JpaRepository<WalEntry, Long> {}
