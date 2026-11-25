package com.eventqr;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventqr.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;

class SchemaTest extends IntegrationTest {

    @Test
    void everyTableHasRowSecurity() {
        List<String> open = jdbc.queryForList("""
                select c.relname from pg_class c join pg_namespace n on n.oid = c.relnamespace
                where n.nspname = 'eventqr' and c.relkind = 'r' and not c.relrowsecurity
                  and c.relname <> 'flyway_schema_history'""", String.class);
        assertThat(open).isEmpty();
    }

    @Test
    void baseTablesExist() {
        List<String> tables = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema = 'eventqr'", String.class);
        assertThat(tables).contains("user_account", "event", "event_registration", "qr_credential",
                "staff_assignment", "scan_purpose", "entry_transaction", "attendance_transaction",
                "visit_transaction", "transaction_log", "certificate");
    }
}
