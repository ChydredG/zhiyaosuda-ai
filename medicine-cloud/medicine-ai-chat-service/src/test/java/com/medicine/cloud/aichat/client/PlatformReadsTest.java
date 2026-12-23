package com.medicine.cloud.aichat.client;

import com.medicine.cloud.aichat.controller.ReceptionController;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class PlatformReadsTest {
    @Test
    void a16OwnerOnlyBoundQueryAndNoFallbackToFullOrder() {
        AtomicReference<MockRestServiceServer> ref = new AtomicReference<>();
        PlatformReads reads = new PlatformReads(new RestTemplateBuilder().additionalCustomizers(
                client -> ref.set(MockRestServiceServer.createServer(client))), "fixture", "http://orders", "http://accounts");
        AiConversationMapper mapper = mock(AiConversationMapper.class);
        AiConversationEntity session = new AiConversationEntity();
        session.setStatus("ACTIVE");
        when(mapper.selectOwned(7L,13L)).thenReturn(session);
        ReceptionController controller = new ReceptionController(null,reads,mapper,true);
        assertThrows(BusinessException.class, () -> controller.orders("",13L,42L));
        assertThrows(BusinessException.class, () -> controller.orders("8",13L,42L));
        assertThrows(BusinessException.class, () -> new ReceptionController(null,reads,mapper,false).orders("7",13L,42L));
        MockRestServiceServer server = ref.get();
        for (int i = 0; i < 4; ++i) {
            org.springframework.test.web.client.ResponseActions next = server.expect(requestTo("http://orders/internal/orders/ai/digests"))
                    .andExpect(method(HttpMethod.POST)).andExpect(header("X-Internal-Token","fixture"))
                    .andExpect(content().json("{\"userId\":7,\"orderId\":42}",true));
            if (i == 0) next.andRespond(withBadRequest());
            if (i == 1) next.andRespond(r -> { throw new SocketTimeoutException(); });
            if (i == 2) next.andRespond(withSuccess("[{\"id\":43}]",MediaType.APPLICATION_JSON));
            if (i == 3) next.andRespond(withSuccess("[{\"id\":42,\"status\":\"DELIVERING\",\"delivery\":\"DELIVERING\","
                    + "\"updated\":\"2026-10-01 11:00:00\",\"suffix\":\"0042\"}]",MediaType.APPLICATION_JSON));
        }
        for (int i = 0; i < 3; ++i) assertThrows(BusinessException.class, () -> controller.orders("7",13L,42L));
        assertEquals("DELIVERING",controller.orders("7",13L,42L).getData().get(0).delivery);
        server.verify();
    }
}
