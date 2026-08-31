package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.OrdersDTO;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.service.OrdersService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/orders")
public class OrdersController extends BaseCrudController<Orders, OrdersDTO, OrdersVO> {

    public OrdersController(OrdersService service) {
        super(service, Orders.class, OrdersVO.class);
    }
}
