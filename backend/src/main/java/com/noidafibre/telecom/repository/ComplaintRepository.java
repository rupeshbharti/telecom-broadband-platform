package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {
    Optional<Complaint> findByIdAndDeletedAtIsNull(Long id);

    Optional<Complaint> findFirstByDedupeKeyAndStatusInAndCreatedAtAfterAndDeletedAtIsNullOrderByCreatedAtAsc(
            String dedupeKey, Collection<String> statuses, OffsetDateTime createdAfter);

    List<Complaint> findByParentComplaintIdAndDeletedAtIsNull(Long parentComplaintId);

    long countByStatusInAndDeletedAtIsNull(Collection<String> statuses);

    @Query("SELECT c.rawTowerCode, COUNT(c) FROM Complaint c WHERE c.tower IS NULL AND c.rawTowerCode IS NOT NULL AND c.deletedAt IS NULL GROUP BY c.rawTowerCode")
    List<Object[]> countUnmatchedTowers();

    @Modifying
    @Query("UPDATE Complaint c SET c.tower.id = :towerId WHERE c.tower IS NULL AND UPPER(TRIM(c.rawTowerCode)) = UPPER(TRIM(:rawCode))")
    int backfillTower(@Param("rawCode") String rawCode, @Param("towerId") Long towerId);
}
