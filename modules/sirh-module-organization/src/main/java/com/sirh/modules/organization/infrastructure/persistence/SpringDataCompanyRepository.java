package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.modules.organization.infrastructure.persistence.entity.CompanyJpaEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataCompanyRepository extends JpaRepository<CompanyJpaEntity, UUID> {

    @Query("select c from CompanyJpaEntity c "
            + "where (:active is null or c.active = :active) "
            + "and (:search is null or lower(c.name) like lower(concat('%', :search, '%')) "
            + "or c.siret like concat('%', :search, '%') "
            + "or lower(coalesce(c.city, '')) like lower(concat('%', :search, '%'))) "
            + "order by c.name asc")
    Page<CompanyJpaEntity> search(
            @Param("active") Boolean active, @Param("search") String search, Pageable pageable);

    boolean existsBySiret(String siret);

    boolean existsBySiretAndIdNot(String siret, UUID id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);
}
