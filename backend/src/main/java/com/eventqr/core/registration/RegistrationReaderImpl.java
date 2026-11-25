package com.eventqr.core.registration;

import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class RegistrationReaderImpl implements RegistrationReader {
    private final EventRegistrationRepository registrations;

    RegistrationReaderImpl(EventRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @Override
    public Optional<RegistrationInfo> find(Long eventId, Long attendeeId) {
        return registrations.info(eventId, attendeeId);
    }

    @Override
    public RegistrationInfo require(Long registrationId) {
        return registrations.info(registrationId).orElseThrow(RegistrationService::missing);
    }

    @Override
    public List<RegistrationInfo> listByEvent(Long eventId) {
        return registrations.listByEvent(eventId);
    }
}
