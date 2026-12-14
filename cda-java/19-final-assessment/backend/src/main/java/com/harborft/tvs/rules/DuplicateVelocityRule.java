package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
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
 * <p>TODO (apprentice): implement {@link #evaluate(RuleContext)} and the velocity
 * helper. See {@code docs/threat-model.md} for the replay / injection risks this rule
 * mitigates, and {@code AmountBoundsRule} for the basic pattern.</p>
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
        // TODO: implement per docs/threat-model.md and the rule spec.
        //  1. Reject (DUPLICATE_TXN) if the transactionId is already in the audit store
        //     (use auditRepository.countByTransactionId — a BOUND parameter, never
        //     concatenated SQL).
        //  2. Reject (DUPLICATE_TXN) if the account exceeds the velocity window.
        //  3. Otherwise pass.
        // Until implemented, fail closed: reject rather than default-allow.
        return RuleResult.fail(ReasonCode.DUPLICATE_TXN);
    }

    /**
     * TODO (apprentice): return true when the account has exceeded {@code maxPerWindow}
     * acceptances within {@code window}. Use {@code Instant.now(clock)} and the
     * {@code recentByAccount} map. Remember to evict entries older than the window.
     */
    private boolean exceedsVelocity(String accountId) {
        // TODO: implement the sliding-window check.
        throw new UnsupportedOperationException(
                "exceedsVelocity not implemented — see docs/threat-model.md");
    }
}
