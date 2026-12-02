package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.TelecomCircle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelecomCircleRepository extends JpaRepository<TelecomCircle, Long> {
    Optional<TelecomCircle> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
