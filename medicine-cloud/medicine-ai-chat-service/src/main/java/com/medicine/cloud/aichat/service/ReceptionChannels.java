package com.medicine.cloud.aichat.service;

import com.medicine.cloud.aichat.client.PlatformReads;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ReceptionChannels {
    final boolean orderRead;
    final int minutes;
    final List<String> targets = new ArrayList<>();
    private final Map<Long,String> roles = new HashMap<>();
    private final PlatformReads reads;
    final ServiceEntries entries;

    public ReceptionChannels(PlatformReads reads, ServiceEntries entries, @Value("${medicine.reception.order-read}") boolean orders,
            @Value("${medicine.reception.accepting}") boolean accepting,
            @Value("${medicine.reception.support}") String support,
            @Value("${medicine.reception.pharmacist}") String pharmacist,
            @Value("${medicine.reception.queue-minutes}") int minutes) {
        this.reads = reads;
        this.entries = entries;
        this.orderRead = orders;
        if (minutes < 1 || minutes > 1440) throw new IllegalArgumentException("Invalid queue timeout");
        this.minutes = minutes;
        add("SUPPORT", support, accepting);
        add("PHARMACIST", pharmacist, accepting);
    }

    private void add(String target, String config, boolean accepting) {
        for (String item : config.split(",")) {
            if (item.trim().isEmpty()) continue;
            long id = Long.parseLong(item.trim());
            if (id <= 0 || roles.put(id, target) != null)
                throw new IllegalArgumentException("Invalid or overlapping reception roles");
            if (accepting && !targets.contains(target)) targets.add(target);
        }
    }

    String role(long id) {
        String role = roles.get(id);
        if (role == null || !reads.activeAdmin(id))
            throw new BusinessException("DESK_DENIED", "接待权限未开通或暂时无法核验");
        return role;
    }
}
