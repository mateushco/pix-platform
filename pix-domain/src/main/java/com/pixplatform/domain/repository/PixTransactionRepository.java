package com.pixplatform.domain.repository;

import com.pixplatform.domain.model.PixTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PixTransactionRepository extends JpaRepository<PixTransaction, String> {
}
