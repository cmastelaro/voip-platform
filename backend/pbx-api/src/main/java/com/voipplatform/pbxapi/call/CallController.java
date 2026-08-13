package com.voipplatform.pbxapi.call;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.Map;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private final CallRegistry registry;
    private final CallRecordRepository records;

    public CallController(CallRegistry registry, CallRecordRepository records) {
        this.registry = registry;
        this.records = records;
    }

    /** Calls currently in progress. Served from memory. */
    @GetMapping("/active")
    public Map<String, Object> active() {
        Collection<ActiveCall> calls = registry.active();
        return Map.of("count", calls.size(), "calls", calls);
    }

    /** Completed calls, most recent first. */
    @GetMapping
    public Page<CallRecord> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) String caller) {

        PageRequest pageable = PageRequest.of(page, Math.min(size, 100));

        return (caller == null || caller.isBlank())
                ? records.findAllByOrderByStartedAtDesc(pageable)
                : records.findByCallerNumberOrderByStartedAtDesc(caller, pageable);
    }
}
