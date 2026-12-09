package com.rti.legacy.reporting;

import org.junit.jupiter.api.Test;

class MigratedReportTest {
    @Test void seededBalance() { new Lesson24ReportCases().seededBalance(); }
    @Test void lowBalance() { new Lesson24ReportCases().lowBalance(); }
    @Test void inclusiveThreshold() { new Lesson24ReportCases().inclusiveThreshold(); }
    @Test void fundedAccounts() { new Lesson24ReportCases().fundedAccounts(); }
    @Test void strictThreshold() { new Lesson24ReportCases().strictThreshold(); }
    @Test void emptyLedgers() { new Lesson24ReportCases().emptyLedgers(); }
}
