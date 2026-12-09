package com.rti.legacy.reporting;

import com.rti.legacy.accounts.*;
import com.rti.legacy.common.*;
import com.rti.legacy.ledger.*;
import java.util.*;
import java.util.stream.Collectors;

/** Positive controls migrated from Lesson 24 ReportAbuseCaseTest, using a fresh fixture per case. */
public final class Lesson24ReportCases {
    private final ReportService reports;

    public Lesson24ReportCases() {
        AccountRepository repo = new AccountRepository();
        repo.init();
        GlobalState state = new GlobalState();
        AccountService accounts = new AccountService(repo, new AuditLog(), state);
        reports = new ReportService(accounts, new LedgerService(accounts, repo), state);
    }

    private void search(String filter, Set<String> expected) {
        Set<String> actual = reports.search(filter).stream()
                .map(row -> (String) row.get("accountId")).collect(Collectors.toSet());
        equal(expected, actual);
    }

    private void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("expected " + expected + ", got " + actual);
    }

    public void seededBalance() { equal(50_000L, reports.accountSummary("A-100").get("balance")); }
    public void lowBalance() { search("balance<30000", Set.of("A-300")); }
    public void inclusiveThreshold() { search("balance >= 100000", Set.of("A-200")); }
    public void fundedAccounts() { search("balance>0", Set.of("A-100","A-200","A-300")); }
    public void strictThreshold() { search("balance>100000", Set.of()); }
    public void emptyLedgers() { search("entries=0", Set.of("A-100","A-200","A-300")); }
}
