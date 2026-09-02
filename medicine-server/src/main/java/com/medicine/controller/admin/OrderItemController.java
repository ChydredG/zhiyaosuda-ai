package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.vo.OrderItemVO;
import com.medicine.service.OrderItemService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/order-items")
public class OrderItemController extends BaseReadOnlyController<OrderItem, OrderItemVO> {

    public OrderItemController(OrderItemService service) {
        super(service, OrderItemVO.class);
    }
}
