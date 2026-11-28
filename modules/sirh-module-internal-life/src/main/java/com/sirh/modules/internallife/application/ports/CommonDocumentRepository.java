package com.sirh.modules.internallife.application.ports;

import com.sirh.modules.internallife.domain.CommonDocument;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommonDocumentRepository {

    Optional<CommonDocument> findById(UUID id);

    List<CommonDocument> findAll();

    boolean existsByContractTypeId(UUID contractTypeId);

    CommonDocument save(CommonDocument document);

    void deleteById(UUID id);
}
