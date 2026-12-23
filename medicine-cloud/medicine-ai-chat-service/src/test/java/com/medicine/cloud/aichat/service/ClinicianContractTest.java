package com.medicine.cloud.aichat.service;

import org.junit.jupiter.api.Test;

import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** 无机构协议时的验收样例，模拟方只存在于 test 源集。没有生产回调端点。 */
class ClinicianContractTest {
    private Map<?,?> action(String url) {
        Map<String,Object> saved = new HashMap<>();
        saved.put("entryCodeV1","CLINICIAN");
        saved.put("riskLevel","CAUTION");
        saved.put("needHumanHandoff",false);
        return (Map<?,?>)new ServiceEntries(true,"","https://pharmacy.example.test",url)
                .present(saved,"INFO").get("serviceAction");
    }

    @Test
    void h07UnavailableRemainsClinician() {
        for (String url : Arrays.asList("", "http://example.test","https://fake@clinic.example.test")) {
            assertEquals("CLINICIAN", action(url).get("target"));
            assertEquals(false,action(url).get("available"));
            assertFalse(action(url).containsKey("url"));
        }
    }

    @Test
    void h08RedirectIsNotAcceptance() {
        Map<?,?> link = action("https://clinic.example.test/start");
        assertEquals(true,link.get("available"));
        assertEquals("CONTACT",link.get("kind"));
        assertEquals("https://clinic.example.test/start",link.get("url"));
        assertFalse(link.containsKey("state") || link.containsKey("ticket"));
    }

    /** authenticatedProvider 由模拟传输层提供，不采信消息体内的来源声明。 */
    static class Partner {
        boolean accepting = true;
        final Map<String,List<String>> events = new HashMap<>();
        boolean submit(String key, String recipient, String purpose, boolean confirmed) {
            if (!accepting || !confirmed || !"clinic-a".equals(recipient) || !"CONSULT".equals(purpose)) return false;
            events.putIfAbsent(key,new ArrayList<>());
            return true;
        }
        String query(String key) {
            List<String> timeline = events.get(key);
            return timeline == null || timeline.isEmpty() ? "UNKNOWN" : timeline.get(timeline.size()-1);
        }
        boolean receive(String authenticatedProvider, String key, int sequence, String state) {
            List<String> timeline = events.get(key);
            if (!"clinic-a".equals(authenticatedProvider) || timeline == null || sequence < 1) return false;
            if (sequence <= timeline.size()) return timeline.get(sequence-1).equals(state);
            if (sequence != timeline.size()+1 || sequence > 3 ||
                    !Arrays.asList("QUEUING","HUMAN_SERVING","COMPLETED").get(sequence-1).equals(state)) return false;
            timeline.add(state);
            return true;
        }
    }

    @Test
    void h09AuthenticatedCorrelatedOrderedReconciliationAfterShutdown() {
        Partner partner = new Partner();
        assertFalse(partner.submit("r","clinic-a","CONSULT",false));
        assertFalse(partner.submit("r","clinic-b","CONSULT",true));
        assertTrue(partner.submit("r","clinic-a","CONSULT",true));
        assertFalse(partner.receive("clinic-b","r",1,"QUEUING"));
        assertFalse(partner.receive("clinic-a","wrong",1,"QUEUING"));
        assertFalse(partner.receive("clinic-a","r",2,"HUMAN_SERVING"));
        assertEquals("UNKNOWN",partner.query("r"));
        assertTrue(partner.receive("clinic-a","r",1,"QUEUING"));
        assertTrue(partner.receive("clinic-a","r",1,"QUEUING"));
        assertFalse(partner.receive("clinic-a","r",1,"HUMAN_SERVING"));
        partner.accepting = false;
        assertFalse(partner.submit("r2","clinic-a","CONSULT",true));
        assertTrue(partner.receive("clinic-a","r",2,"HUMAN_SERVING"));
        assertEquals("HUMAN_SERVING",partner.query("r"));
        assertTrue(partner.receive("clinic-a","r",3,"COMPLETED"));
        assertTrue(partner.receive("clinic-a","r",1,"QUEUING"));
        assertEquals("COMPLETED",partner.query("r"));
    }
}
