package com.sirh.modules.internallife.application.ports;

import com.sirh.modules.internallife.domain.RseIdea;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RseIdeaRepository {

    Optional<RseIdea> findById(UUID id);

    List<RseIdea> findAll();

    List<RseIdea> findByAuthorEmployeeId(UUID authorEmployeeId);

    boolean existsByLocationId(UUID locationId);

    RseIdea save(RseIdea idea);

    void deleteById(UUID id);
}
