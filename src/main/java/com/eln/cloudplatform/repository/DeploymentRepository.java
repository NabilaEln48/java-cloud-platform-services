package com.eln.cloudplatform.repository;

import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.DeploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeploymentRepository extends JpaRepository<Deployment, Long> {

    long countByStatus(DeploymentStatus status);

    @Query("""
            SELECT d FROM Deployment d
            WHERE (:tenantId IS NULL OR d.tenant.id = :tenantId)
              AND (:status IS NULL OR d.status = :status)
            """)
    Page<Deployment> search(@Param("tenantId") Long tenantId,
                            @Param("status") DeploymentStatus status,
                            Pageable pageable);
}
