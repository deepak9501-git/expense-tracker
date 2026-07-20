package com.expensetracker.repository;

import com.expensetracker.entity.LoanTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanTransactionRepository extends JpaRepository<LoanTransaction, Long> {
    List<LoanTransaction> findByUserIdOrderByCreatedAtDesc(Long userId);
}
