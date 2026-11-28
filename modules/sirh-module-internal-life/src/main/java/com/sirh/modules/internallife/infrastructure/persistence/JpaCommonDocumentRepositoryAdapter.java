package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.application.ports.CommonDocumentRepository;
import com.sirh.modules.internallife.domain.CommonDocument;
import com.sirh.modules.internallife.infrastructure.persistence.entity.CommonDocumentJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaCommonDocumentRepositoryAdapter implements CommonDocumentRepository {

    private final SpringDataCommonDocumentRepository springRepo;

    public JpaCommonDocumentRepositoryAdapter(SpringDataCommonDocumentRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<CommonDocument> findById(UUID id) {
        return springRepo.findById(id).map(JpaCommonDocumentRepositoryAdapter::toDomain);
    }

    @Override
    public List<CommonDocument> findAll() {
        return springRepo.findAll().stream()
                .map(JpaCommonDocumentRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByContractTypeId(UUID contractTypeId) {
        return springRepo.existsByContractTypeId(contractTypeId);
    }

    @Override
    public CommonDocument save(CommonDocument doc) {
        CommonDocumentJpaEntity e =
                springRepo.findById(doc.getId()).orElseGet(CommonDocumentJpaEntity::new);
        e.setId(doc.getId());
        e.setCompanyId(doc.getCompanyId());
        e.setContractTypeId(doc.getContractTypeId());
        e.setCategory(doc.getCategory());
        e.setTitle(doc.getTitle());
        e.setDescription(doc.getDescription());
        e.setWelcomeKit(doc.isWelcomeKit());
        e.setArchived(doc.isArchived());
        e.setStorageKey(doc.getStorageKey());
        e.setOriginalFileName(doc.getOriginalFileName());
        e.setContentType(doc.getContentType());
        e.setSizeBytes(doc.getSizeBytes());
        e.setSha256Hash(doc.getSha256Hash());
        return toDomain(springRepo.saveAndFlush(e));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static CommonDocument toDomain(CommonDocumentJpaEntity e) {
        return CommonDocument.reconstitute(
                e.getId(),
                e.getCompanyId(),
                e.getContractTypeId(),
                e.getCategory(),
                e.getTitle(),
                e.getDescription(),
                e.isWelcomeKit(),
                e.isArchived(),
                e.getStorageKey(),
                e.getOriginalFileName(),
                e.getContentType(),
                e.getSizeBytes(),
                e.getSha256Hash(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
