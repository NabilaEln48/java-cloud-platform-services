package com.eln.cloudplatform.service;

import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.exception.NotFoundException;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InstanceService {

    private final ServiceInstanceRepository instances;

    public InstanceService(ServiceInstanceRepository instances) {
        this.instances = instances;
    }

    @Transactional(readOnly = true)
    public ServiceInstance get(Long id) {
        return instances.findById(id)
                .orElseThrow(() -> new NotFoundException("Instance not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<ServiceInstance> search(Long tenantId, InstanceState state,
                                        InstanceType type, String regionCode,
                                        Pageable pageable) {
        return instances.search(tenantId, state, type, regionCode, pageable);
    }

    public ServiceInstance start(Long id) {
        return transition(id, InstanceState.RUNNING);
    }

    public ServiceInstance stop(Long id) {
        return transition(id, InstanceState.STOPPED);
    }

    public ServiceInstance terminate(Long id) {
        return transition(id, InstanceState.TERMINATED);
    }

    /**
     * Applies a lifecycle transition, rejecting illegal moves with 409.
     * PROVISIONING -> RUNNING is only reachable through deployment
     * completion; a direct start of a provisioning instance is rejected
     * here so the deployment record stays the source of truth.
     */
    public ServiceInstance transition(Long id, InstanceState target) {
        ServiceInstance instance = get(id);
        if (instance.getState() == InstanceState.PROVISIONING && target == InstanceState.RUNNING) {
            throw new ConflictException("Instance " + id
                    + " is still provisioning; complete its deployment to start it");
        }
        if (!instance.getState().canTransitionTo(target)) {
            throw new ConflictException("Illegal transition for instance " + id + ": "
                    + instance.getState() + " -> " + target);
        }
        instance.setState(target);
        return instances.save(instance);
    }
}
