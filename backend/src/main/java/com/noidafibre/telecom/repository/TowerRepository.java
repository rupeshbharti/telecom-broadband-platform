package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.Tower;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface TowerRepository extends JpaRepository<Tower, Long>, JpaSpecificationExecutor<Tower> {
    Optional<Tower> findByTowerCodeIgnoreCase(String towerCode);
    boolean existsByTowerCodeIgnoreCase(String towerCode);
}
