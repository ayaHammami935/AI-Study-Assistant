package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.Summary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SummaryRepository extends JpaRepository<Summary, Long> { }
