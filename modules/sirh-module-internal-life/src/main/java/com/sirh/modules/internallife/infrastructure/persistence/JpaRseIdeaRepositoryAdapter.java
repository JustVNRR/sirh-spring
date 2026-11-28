package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.application.ports.RseIdeaRepository;
import com.sirh.modules.internallife.domain.RseIdea;
import com.sirh.modules.internallife.domain.RseIdea.IdeaAttachment;
import com.sirh.modules.internallife.infrastructure.persistence.entity.RseIdeaJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaRseIdeaRepositoryAdapter implements RseIdeaRepository {

    private final SpringDataRseIdeaRepository springRepo;

    public JpaRseIdeaRepositoryAdapter(SpringDataRseIdeaRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<RseIdea> findById(UUID id) {
        return springRepo.findById(id).map(JpaRseIdeaRepositoryAdapter::toDomain);
    }

    @Override
    public List<RseIdea> findAll() {
        return springRepo.findAll().stream()
                .map(JpaRseIdeaRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<RseIdea> findByAuthorEmployeeId(UUID authorEmployeeId) {
        return springRepo.findByAuthorEmployeeId(authorEmployeeId).stream()
                .map(JpaRseIdeaRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByLocationId(UUID locationId) {
        return springRepo.existsByLocationId(locationId);
    }

    @Override
    public RseIdea save(RseIdea idea) {
        RseIdeaJpaEntity e = springRepo.findById(idea.getId()).orElseGet(RseIdeaJpaEntity::new);
        e.setId(idea.getId());
        e.setAuthorEmployeeId(idea.getAuthorEmployeeId());
        e.setLocationId(idea.getLocationId());
        e.setTitle(idea.getTitle());
        e.setDescription(idea.getDescription());
        e.setStatus(idea.getStatus());
        e.setHrComment(idea.getHrComment());
        e.setTreatedByUserId(idea.getTreatedByUserId());
        e.setTreatedAtUtc(idea.getTreatedAtUtc());
        if (idea.getAttachment() != null) {
            e.setAttachmentStorageKey(idea.getAttachment().storageKey());
            e.setAttachmentFileName(idea.getAttachment().originalFileName());
            e.setAttachmentContentType(idea.getAttachment().contentType());
            e.setAttachmentSizeBytes(idea.getAttachment().sizeBytes());
            e.setAttachmentSha256Hash(idea.getAttachment().sha256Hash());
        } else {
            e.setAttachmentStorageKey(null);
            e.setAttachmentFileName(null);
            e.setAttachmentContentType(null);
            e.setAttachmentSizeBytes(null);
            e.setAttachmentSha256Hash(null);
        }
        return toDomain(springRepo.saveAndFlush(e));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static RseIdea toDomain(RseIdeaJpaEntity e) {
        IdeaAttachment att = e.getAttachmentStorageKey() == null
                ? null
                : new IdeaAttachment(
                        e.getAttachmentStorageKey(),
                        e.getAttachmentFileName(),
                        e.getAttachmentContentType(),
                        e.getAttachmentSizeBytes() != null ? e.getAttachmentSizeBytes() : 0L,
                        e.getAttachmentSha256Hash());
        return RseIdea.reconstitute(
                e.getId(),
                e.getAuthorEmployeeId(),
                e.getLocationId(),
                e.getTitle(),
                e.getDescription(),
                e.getStatus(),
                e.getHrComment(),
                e.getTreatedByUserId(),
                e.getTreatedAtUtc(),
                att,
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
