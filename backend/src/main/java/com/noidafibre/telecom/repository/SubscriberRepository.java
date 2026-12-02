package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.Subscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface SubscriberRepository extends JpaRepository<Subscriber, Long>, JpaSpecificationExecutor<Subscriber> {
    Optional<Subscriber> findByIdAndDeletedAtIsNull(Long id);
    Optional<Subscriber> findByMobileAndDeletedAtIsNull(String mobile);
    Optional<Subscriber> findByAccountNumberAndDeletedAtIsNull(String accountNumber);
    boolean existsByMobile(String mobile);
    boolean existsByAccountNumber(String accountNumber);
}
