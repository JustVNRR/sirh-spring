package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.modules.organization.infrastructure.persistence.entity.LocationJpaEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataLocationRepository extends JpaRepository<LocationJpaEntity, UUID> {

    @Query("select l from LocationJpaEntity l "
            + "where (:published is null or l.published = :published) "
            + "and (:companyId is null or l.companyId = :companyId) "
            + "and (:search is null or lower(l.name) like lower(concat('%', :search, '%')) "
            + "or lower(coalesce(l.city, '')) like lower(concat('%', :search, '%'))) "
            + "order by l.name asc")
    Page<LocationJpaEntity> search(
            @Param("published") Boolean published,
            @Param("companyId") UUID companyId,
            @Param("search") String search,
            Pageable pageable);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);
}
