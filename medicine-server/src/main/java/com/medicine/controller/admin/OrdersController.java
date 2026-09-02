package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.service.OrdersService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/orders")
public class OrdersController extends BaseReadOnlyController<Orders, OrdersVO> {

    public OrdersController(OrdersService service) {
        super(service, OrdersVO.class);
    }
}
