package com.eventqr.core.scan;

import com.eventqr.integration.AttendanceRecordReader;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
class AttendanceRecordReaderImpl implements AttendanceRecordReader {
    private final EntryTransactionRepository entries;
    private final AttendanceTransactionRepository attendances;

    AttendanceRecordReaderImpl(EntryTransactionRepository entries, AttendanceTransactionRepository attendances) {
        this.entries = entries;
        this.attendances = attendances;
    }

    @Override
    public List<Long> attendedRegistrations(Long eventId) {
        return firstAttendedByRegistration(eventId).keySet().stream().sorted().toList();
    }

    @Override
    public boolean hasAttended(Long registrationId) {
        return entries.existsByRegistrationId(registrationId) || attendances.existsByRegistrationId(registrationId);
    }

    @Override
    public Optional<Instant> firstAttendedAt(Long registrationId) {
        return Stream.concat(
                        entries.findByRegistrationId(registrationId).stream(),
                        attendances.findByRegistrationId(registrationId).stream())
                .map(ScanRecord::getScannedAt).min(Instant::compareTo);
    }

    @Override
    public Map<Long, Instant> firstAttendedByRegistration(Long eventId) {
        Map<Long, Instant> first = new HashMap<>();
        Stream.concat(entries.ofEvent(eventId).stream(), attendances.ofEvent(eventId).stream())
                .forEach(t -> first.merge(t.getRegistrationId(), t.getScannedAt(), (a, b) -> a.isBefore(b) ? a : b));
        return first;
    }
}
