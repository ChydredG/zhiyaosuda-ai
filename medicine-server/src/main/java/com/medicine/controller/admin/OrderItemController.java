package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.service.OrderItemService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/order-items")
public class OrderItemController extends BaseCrudController<OrderItem> {

    public OrderItemController(OrderItemService service) {
        super(service);
    }
}
