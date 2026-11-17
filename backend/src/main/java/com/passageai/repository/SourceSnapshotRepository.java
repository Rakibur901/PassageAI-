package com.passageai.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.passageai.model.SourceSnapshot;

public interface SourceSnapshotRepository extends JpaRepository<SourceSnapshot, UUID> {}
