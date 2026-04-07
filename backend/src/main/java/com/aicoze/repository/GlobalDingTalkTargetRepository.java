package com.aicoze.repository;

import com.aicoze.entity.GlobalDingTalkTarget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GlobalDingTalkTargetRepository extends JpaRepository<GlobalDingTalkTarget, Long> {

    List<GlobalDingTalkTarget> findAllByOrderBySortOrderAsc();
}
