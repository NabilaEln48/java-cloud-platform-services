package com.eln.cloudplatform.repository;

import com.eln.cloudplatform.model.UsageEvent;
import com.eln.cloudplatform.model.UsageMetric;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface UsageEventRepository extends JpaRepository<UsageEvent, Long> {

    List<UsageEvent> findByTenantIdAndRecordedAtGreaterThanEqualAndRecordedAtLessThan(
            Long tenantId, Instant from, Instant to);

    @Query("""
            SELECT u FROM UsageEvent u
            WHERE (:instanceId IS NULL OR u.instance.id = :instanceId)
              AND (:tenantId IS NULL OR u.tenant.id = :tenantId)
              AND (:metric IS NULL OR u.metric = :metric)
            """)
    Page<UsageEvent> search(@Param("instanceId") Long instanceId,
                            @Param("tenantId") Long tenantId,
                            @Param("metric") UsageMetric metric,
                            Pageable pageable);
}
