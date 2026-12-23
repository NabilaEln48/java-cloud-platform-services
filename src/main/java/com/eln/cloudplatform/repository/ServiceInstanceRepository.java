package com.eln.cloudplatform.repository;

import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.ServiceInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ServiceInstanceRepository extends JpaRepository<ServiceInstance, Long> {

    long countByTenantIdAndStateNot(Long tenantId, InstanceState state);

    long countByTenantIdAndTypeAndStateNot(Long tenantId, InstanceType type, InstanceState state);

    long countByState(InstanceState state);

    long countByType(InstanceType type);

    boolean existsByTenantIdAndNameAndStateNot(Long tenantId, String name, InstanceState state);

    List<ServiceInstance> findByTenantIdAndState(Long tenantId, InstanceState state);

    List<ServiceInstance> findByRegionIdAndStateNot(Long regionId, InstanceState state);

    @Query("""
            SELECT i FROM ServiceInstance i
            WHERE (:tenantId IS NULL OR i.tenant.id = :tenantId)
              AND (:state IS NULL OR i.state = :state)
              AND (:type IS NULL OR i.type = :type)
              AND (:regionCode IS NULL OR i.region.code = :regionCode)
            """)
    Page<ServiceInstance> search(@Param("tenantId") Long tenantId,
                                 @Param("state") InstanceState state,
                                 @Param("type") InstanceType type,
                                 @Param("regionCode") String regionCode,
                                 Pageable pageable);
}
