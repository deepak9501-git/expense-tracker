package com.expensetracker.service;

import com.expensetracker.dto.LoanActionRequest;
import com.expensetracker.dto.LoanLimitRequest;
import com.expensetracker.dto.LoanSummaryResponse;
import com.expensetracker.dto.LoanTransactionResponse;
import com.expensetracker.entity.LoanTransaction;
import com.expensetracker.entity.LoanTransactionType;
import com.expensetracker.entity.NotificationType;
import com.expensetracker.entity.User;
import com.expensetracker.exception.BadRequestException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.LoanTransactionRepository;
import com.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LoanService {

    private final UserRepository userRepository;
    private final LoanTransactionRepository loanTransactionRepository;
    private final NotificationService notificationService;

    public LoanService(UserRepository userRepository,
                       LoanTransactionRepository loanTransactionRepository,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.loanTransactionRepository = loanTransactionRepository;
        this.notificationService = notificationService;
    }

    public LoanSummaryResponse getSummary(Long userId) {
        User user = getUser(userId);
        List<LoanTransactionResponse> tx = loanTransactionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(LoanTransactionResponse::from)
                .collect(Collectors.toList());
        return LoanSummaryResponse.from(user, tx);
    }

    @Transactional
    public LoanSummaryResponse setCreditLimit(Long userId, LoanLimitRequest request) {
        User user = getUser(userId);
        if (request.getCreditLimit().compareTo(user.getLoanOutstanding()) < 0) {
            throw new BadRequestException("Credit limit cannot be less than outstanding loan balance");
        }
        user.setLoanCreditLimit(request.getCreditLimit());
        userRepository.save(user);
        return getSummary(userId);
    }

    @Transactional
    public LoanSummaryResponse borrow(Long userId, LoanActionRequest request) {
        return recordBorrow(userId, request, true);
    }

    /**
     * Called when user confirms an over-budget expense; records loan for the overage amount only.
     */
    @Transactional
    public void borrowForBudgetOverage(Long userId, BigDecimal amount, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        LoanActionRequest request = new LoanActionRequest();
        request.setAmount(amount);
        request.setDescription(description != null ? description : "Auto-loan for over-budget expense");
        recordBorrow(userId, request, false);
        User user = getUser(userId);
        notificationService.notifyOverBudgetLoan(userId, amount, user.getLoanOutstanding());
    }

    /** Reduce outstanding when an expense-linked auto-loan is removed or reduced. */
    @Transactional
    public void reverseAutoLoan(Long userId, BigDecimal amount, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        User user = getUser(userId);
        BigDecimal reversal = amount.min(user.getLoanOutstanding());
        if (reversal.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        user.setLoanOutstanding(user.getLoanOutstanding().subtract(reversal));
        userRepository.save(user);
        LoanActionRequest request = new LoanActionRequest();
        request.setAmount(reversal);
        request.setDescription(description != null ? description : "Loan reversal for expense change");
        saveTransaction(userId, request, LoanTransactionType.REPAY);
    }

    private LoanSummaryResponse recordBorrow(Long userId, LoanActionRequest request, boolean notify) {
        User user = getUser(userId);
        if (user.getLoanCreditLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Set your loan credit limit on the Loans page first");
        }
        BigDecimal available = user.getLoanCreditLimit().subtract(user.getLoanOutstanding());
        if (request.getAmount().compareTo(available) > 0) {
            throw new BadRequestException(String.format(
                    "Not eligible: requested %s but only %s available (limit %s, outstanding %s)",
                    request.getAmount(), available, user.getLoanCreditLimit(), user.getLoanOutstanding()));
        }
        user.setLoanOutstanding(user.getLoanOutstanding().add(request.getAmount()));
        userRepository.save(user);
        saveTransaction(userId, request, LoanTransactionType.BORROW);
        if (notify) {
            notificationService.notifyUser(userId,
                    "Loan borrowed: " + request.getAmount() + ". Outstanding: " + user.getLoanOutstanding(),
                    NotificationType.SYSTEM, "Expense Tracker - Loan");
        }
        return getSummary(userId);
    }

    @Transactional
    public LoanSummaryResponse repay(Long userId, LoanActionRequest request) {
        User user = getUser(userId);
        if (request.getAmount().compareTo(user.getLoanOutstanding()) > 0) {
            throw new BadRequestException("Repayment cannot exceed outstanding balance of " + user.getLoanOutstanding());
        }
        user.setLoanOutstanding(user.getLoanOutstanding().subtract(request.getAmount()));
        userRepository.save(user);
        saveTransaction(userId, request, LoanTransactionType.REPAY);
        return getSummary(userId);
    }

    /** Internal repay when outstanding loan is settled from next month's budget (cron). */
    @Transactional
    public BigDecimal repayFromBudgetDeduction(Long userId, BigDecimal amount, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        User user = getUser(userId);
        BigDecimal repayment = amount.min(user.getLoanOutstanding());
        if (repayment.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        user.setLoanOutstanding(user.getLoanOutstanding().subtract(repayment));
        userRepository.save(user);
        LoanActionRequest request = new LoanActionRequest();
        request.setAmount(repayment);
        request.setDescription(description);
        saveTransaction(userId, request, LoanTransactionType.REPAY);
        return repayment;
    }

    private void saveTransaction(Long userId, LoanActionRequest request, LoanTransactionType type) {
        LoanTransaction tx = new LoanTransaction();
        tx.setUserId(userId);
        tx.setAmount(request.getAmount());
        tx.setType(type);
        tx.setDescription(request.getDescription());
        loanTransactionRepository.save(tx);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
