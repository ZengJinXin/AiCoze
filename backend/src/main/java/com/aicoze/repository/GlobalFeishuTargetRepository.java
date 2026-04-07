package com.aicoze.repository;

import com.aicoze.entity.GlobalFeishuTarget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GlobalFeishuTargetRepository extends JpaRepository<GlobalFeishuTarget, Long> {

    List<GlobalFeishuTarget> findAllByOrderBySortOrderAsc();
}
