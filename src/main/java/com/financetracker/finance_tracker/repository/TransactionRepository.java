package com.financetracker.finance_tracker.repository;

import com.financetracker.finance_tracker.entity.Transaction;
import com.financetracker.finance_tracker.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    Page<Transaction> findByType(TransactionType type, Pageable pageable);

    Page<Transaction> findByCategoryId(Long categoryId, Pageable pageable);

    Page<Transaction> findByTypeAndCategoryId(TransactionType type, Long categoryId, Pageable pageable);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.type = :paramName")
    BigDecimal sumAmountByType(@Param("paramName") TransactionType type);

    boolean existsByCategoryId(Long categoryId);
}
