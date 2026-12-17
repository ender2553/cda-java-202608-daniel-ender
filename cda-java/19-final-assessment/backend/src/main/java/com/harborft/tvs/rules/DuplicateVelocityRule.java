package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.AuditDecisionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rule 4: reject a transactionId already recorded in the audit trail (replay/duplicate),
 * and reject an account that exceeds a simple per-account velocity window.
 * Fails with {@link ReasonCode#DUPLICATE_TXN}.
 *
 * <p>SECURITY: the duplicate check MUST query the audit store with a bound parameter
 * ({@code auditRepository.countByTransactionId(...)}) — never string-concatenated SQL —
 * so a hostile transactionId cannot subvert the query. Velocity state is server-side;
 * the client cannot reset it.</p>
 *
 * <p>The collaborators you need are already injected for you:
 * <ul>
 *   <li>{@code auditRepository} — call {@code countByTransactionId(transactionId)} to
 *       detect a replay/duplicate.</li>
 *   <li>{@code clock} — use {@code Instant.now(clock)} so the velocity window is testable.</li>
 *   <li>{@code window} / {@code maxPerWindow} — the per-account sliding-window config.</li>
 *   <li>{@code recentByAccount} — a place to track recent timestamps per account.</li>
 * </ul></p>
 *
 * <p>COMPLETE (apprentice): implement {@link #evaluate(RuleContext)} and the velocity
 * helper. See {@code docs/threat-model.md} for the replay / injection risks this rule
 * mitigates, and {@code AmountBoundsRule} for the basic pattern.</p>
 *
 * <p>Implementation note: the original TODO is retained as starter documentation.
 * Velocity timestamps track attempts that pass this rule, not necessarily transactions
 * ultimately accepted by the complete validation pipeline. The map is in-memory.</p>
 */
@Component
@Order(40)
public class DuplicateVelocityRule implements ValidationRule {

    public static final String ID = "DUPLICATE_VELOCITY";

    private final AuditDecisionRepository auditRepository;
    private final Clock clock;
    private final Duration window;
    private final int maxPerWindow;

    /** Per-account sliding window of recent acceptance timestamps. */
    private final Map<String, Deque<Instant>> recentByAccount = new ConcurrentHashMap<>();

    public DuplicateVelocityRule(
            AuditDecisionRepository auditRepository,
            Clock clock,
            @Value("${tvs.velocity.window-seconds:60}") long windowSeconds,
            @Value("${tvs.velocity.max-per-window:5}") int maxPerWindow) {

        if (windowSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Velocity window must be greater than zero.");
        }

        if (maxPerWindow <= 0) {
            throw new IllegalArgumentException(
                    "Maximum transactions per window must be greater than zero.");
        }

        this.auditRepository = auditRepository;
        this.clock = clock;
        this.window = Duration.ofSeconds(windowSeconds);
        this.maxPerWindow = maxPerWindow;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Duplicate / velocity";
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {

        // Fail closed if required request information is missing.
        if (context == null) {
            return RuleResult.fail(ReasonCode.DUPLICATE_TXN);
        }

        Transaction transaction = context.getTransaction();

        if (transaction == null
                || transaction.getTransactionId() == null
                || transaction.getTransactionId().isBlank()
                || transaction.getAccountId() == null
                || transaction.getAccountId().isBlank()) {

            return RuleResult.fail(ReasonCode.DUPLICATE_TXN);
        }

        String transactionId = transaction.getTransactionId();
        String accountId = transaction.getAccountId();

        // 1. Reject transaction IDs already recorded in the audit database.
        // The repository method uses a bound parameter.
        if (auditRepository.countByTransactionId(transactionId) > 0) {
            return RuleResult.fail(ReasonCode.DUPLICATE_TXN);
        }

        // 2. Reject accounts that exceed the configured sliding window.
        if (exceedsVelocity(accountId)) {
            return RuleResult.fail(ReasonCode.DUPLICATE_TXN);
        }

        // 3. The duplicate and velocity checks passed.
        return RuleResult.pass();
    }

    /**
     * COMPLETE (apprentice): return true when the account has exceeded
     * {@code maxPerWindow} acceptances within {@code window}. Use
     * {@code Instant.now(clock)} and the {@code recentByAccount} map.
     * Remember to evict entries older than the window.
     *
     * Implementation: timestamps are recorded when an attempt passes this rule.
     * The map is server-side and synchronized per account.
     */
    private boolean exceedsVelocity(String accountId) {

        Instant now = Instant.now(clock);
        Instant cutoff = now.minus(window);

        // Used to communicate the result from the map computation.
        boolean[] exceeded = {false};

        recentByAccount.compute(accountId, (key, existing) -> {

            Deque<Instant> timestamps =
                    existing == null ? new ArrayDeque<>() : existing;

            synchronized (timestamps) {

                // Remove timestamps outside the current sliding window.
                while (!timestamps.isEmpty()
                        && !timestamps.peekFirst().isAfter(cutoff)) {

                    timestamps.removeFirst();
                }

                // Reject if the account has already reached its limit.
                if (timestamps.size() >= maxPerWindow) {
                    exceeded[0] = true;
                } else {
                    // Record this attempt because it passed this rule.
                    timestamps.addLast(now);
                }
            }

            return timestamps;
        });

        return exceeded[0];
    }
}
