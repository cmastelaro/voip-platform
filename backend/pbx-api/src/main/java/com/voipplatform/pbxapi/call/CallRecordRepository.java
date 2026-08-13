package com.voipplatform.pbxapi.call;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallRecordRepository extends JpaRepository<CallRecord, Long> {

    Page<CallRecord> findAllByOrderByStartedAtDesc(Pageable pageable);

    Page<CallRecord> findByCallerNumberOrderByStartedAtDesc(String callerNumber, Pageable pageable);
}
