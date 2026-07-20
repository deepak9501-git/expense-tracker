package com.expensetracker.service;

import com.expensetracker.dto.NotificationResponse;
import com.expensetracker.entity.Notification;
import com.expensetracker.entity.NotificationType;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.NotificationRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.util.CurrencyConstants;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final SmsService smsService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               MailService mailService,
                               SmsService smsService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.smsService = smsService;
    }

    @Transactional
    public Notification create(Long userId, String message, NotificationType type) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setMessage(message);
        n.setType(type);
        return notificationRepository.save(n);
    }

    @Transactional
    public void notifyUser(Long userId, String message, NotificationType type, String emailSubject) {
        notifyUser(userId, message, type, emailSubject, message);
    }

    /** In-app/SMS use {@code inAppMessage}; email can use a longer {@code emailBody}. */
    @Transactional
    public void notifyUser(Long userId, String inAppMessage, NotificationType type,
                           String emailSubject, String emailBody) {
        create(userId, inAppMessage, type);
        userRepository.findById(userId).ifPresent(user -> {
            mailService.send(user.getEmail(), emailSubject, emailBody);
            smsService.send(user.getPhone(), inAppMessage);
        });
    }

    @Transactional
    public void notifyUserWithEmailAttachment(Long userId, String inAppMessage, NotificationType type,
                                              String emailSubject, String emailBody,
                                              String attachmentFilename, byte[] attachmentData) {
        create(userId, inAppMessage, type);
        userRepository.findById(userId).ifPresent(user -> {
            mailService.sendWithAttachment(user.getEmail(), emailSubject, emailBody,
                    attachmentFilename, attachmentData, "text/csv");
            smsService.send(user.getPhone(), inAppMessage);
        });
    }

    /** Send budget-exhausted alert at most once per budget label per month. */
    @Transactional
    public void notifyBudgetExhaustedOnce(Long userId, int year, int month, String budgetLabel,
                                          BigDecimal spent, BigDecimal limit) {
        String prefix = String.format("Budget exhausted for %s (%d/%d)", budgetLabel, month, year);
        if (notificationRepository.existsByUserIdAndTypeAndMessageStartingWith(
                userId, NotificationType.BUDGET_EXCEEDED, prefix)) {
            return;
        }
        String inApp = String.format("%s: spent %s%s, limit %s%s. Your monthly budget is exhausted.",
                prefix, CurrencyConstants.SYMBOL, spent, CurrencyConstants.SYMBOL, limit);
        String email = inApp + "\n\nTry to reduce spending for the rest of this month. "
                + "If you continue over budget, loan credit may be used for new expenses.\n\n— Expense Tracker";
        notifyUser(userId, inApp, NotificationType.BUDGET_EXCEEDED,
                "Expense Tracker - Budget Exhausted", email);
    }

    @Transactional
    public void notifyOverBudgetLoan(Long userId, BigDecimal borrowed, BigDecimal outstanding) {
        String inApp = String.format(
                "Over-budget loan: %s%s borrowed. Outstanding loan: %s%s. Repay as soon as possible — "
                        + "unpaid amount may be deducted from next month's budget.",
                CurrencyConstants.SYMBOL, borrowed, CurrencyConstants.SYMBOL, outstanding);
        String email = "Hello,\n\n"
                + String.format("%s%s was borrowed from your loan to cover spending over your budget.\n",
                CurrencyConstants.SYMBOL, borrowed)
                + String.format("Total outstanding loan: %s%s\n\n", CurrencyConstants.SYMBOL, outstanding)
                + "Please repay as soon as possible on the Loans page.\n"
                + "If this amount is still outstanding when the monthly report runs, "
                + "it will be deducted from your next month's overall budget.\n\n"
                + "— Expense Tracker";
        notifyUser(userId, inApp, NotificationType.LOAN_OVER_BUDGET,
                "Expense Tracker - Over-budget loan used", email);
    }

    @Transactional
    public void notifyLoanDeductedFromBudget(Long userId, int year, int month,
                                             BigDecimal deducted, BigDecimal previousLimit,
                                             BigDecimal newLimit, BigDecimal remainingLoan) {
        String prefix = String.format("Loan deducted from %d/%d budget", month, year);
        if (notificationRepository.existsByUserIdAndTypeAndMessageStartingWith(
                userId, NotificationType.LOAN_BUDGET_DEDUCTION, prefix)) {
            return;
        }
        String inApp = String.format(
                "%s: %s%s deducted from your overall budget (was %s%s, now %s%s). "
                        + "Loan repaid: %s%s. Remaining loan: %s%s.",
                prefix, CurrencyConstants.SYMBOL, deducted, CurrencyConstants.SYMBOL, previousLimit,
                CurrencyConstants.SYMBOL, newLimit, CurrencyConstants.SYMBOL, deducted,
                CurrencyConstants.SYMBOL, remainingLoan);
        String email = inApp + "\n\nThis runs automatically after the monthly report if loan was still outstanding.\n\n— Expense Tracker";
        notifyUser(userId, inApp, NotificationType.LOAN_BUDGET_DEDUCTION,
                "Expense Tracker - Loan deducted from budget", email);
    }

    public List<NotificationResponse> listForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .collect(Collectors.toList());
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFlagFalse(userId);
    }

    public boolean hasNotificationStartingWith(Long userId, NotificationType type, String prefix) {
        return notificationRepository.existsByUserIdAndTypeAndMessageStartingWith(userId, type, prefix);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        n.setReadFlag(true);
        notificationRepository.save(n);
    }
}
