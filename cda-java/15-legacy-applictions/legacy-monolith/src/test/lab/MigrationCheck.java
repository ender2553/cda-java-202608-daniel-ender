import com.rti.legacy.reporting.Lesson24ReportCases;

public class MigrationCheck {
    public static void main(String[] args) {
        new Lesson24ReportCases().seededBalance();
        System.out.println("PASS migrated seededBalance");
        new Lesson24ReportCases().lowBalance();
        System.out.println("PASS migrated lowBalance");
        new Lesson24ReportCases().inclusiveThreshold();
        System.out.println("PASS migrated inclusiveThreshold");
        new Lesson24ReportCases().fundedAccounts();
        System.out.println("PASS migrated fundedAccounts");
        new Lesson24ReportCases().strictThreshold();
        System.out.println("PASS migrated strictThreshold");
        new Lesson24ReportCases().emptyLedgers();
        System.out.println("PASS migrated emptyLedgers");
    }
}
