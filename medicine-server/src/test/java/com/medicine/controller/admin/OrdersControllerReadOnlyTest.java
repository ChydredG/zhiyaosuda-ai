package com.medicine.controller.admin;

import com.medicine.service.OrdersService;
import com.medicine.pojo.vo.UserOrderVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.when;

@WebMvcTest(OrdersController.class)
class OrdersControllerReadOnlyTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrdersService ordersService;

    @Test
    void shouldKeepReadEndpointAvailable() throws Exception {
        when(ordersService.adminDetail(1L)).thenReturn(UserOrderVO.builder().id(1L).orderNo("ORDER-001").build());

        mockMvc.perform(get("/api/admin/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").value("ORDER-001"));
    }

    @Test
    void shouldNotExposeGenericOrderWriteEndpoint() throws Exception {
        mockMvc.perform(post("/api/admin/orders")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().is4xxClientError());
    }
}
