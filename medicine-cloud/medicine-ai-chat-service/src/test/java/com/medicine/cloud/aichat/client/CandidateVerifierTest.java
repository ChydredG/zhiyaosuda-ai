package com.medicine.cloud.aichat.client;

import com.medicine.cloud.contract.catalog.AiCandidateBatch.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.net.SocketTimeoutException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;

class CandidateVerifierTest {
    @Test
    void timeoutFailsClosedAndPostsOnlyIds() {
        CandidateVerifier verifier = new CandidateVerifier("http://catalog.test", "test-token");
        RestTemplate http = (RestTemplate) ReflectionTestUtils.getField(verifier, "http");
        MockRestServiceServer server = MockRestServiceServer.bindTo(http).build();
        server.expect(requestTo("http://catalog.test/internal/catalog/ai/candidates/verify"))
                .andExpect(header("X-Internal-Token", "test-token"))
                .andExpect(content().json("{\"items\":[{\"spuId\":11,\"skuId\":101}]}", true))
                .andRespond(withException(new SocketTimeoutException()));
        assertEquals(Status.INVENTORY_UNAVAILABLE,
                verifier.verify(Collections.singletonList(new Item(11L, 101L))).get(0).status);
        server.verify();
    }
}
