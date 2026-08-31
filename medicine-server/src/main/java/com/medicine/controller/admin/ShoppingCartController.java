package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.service.ShoppingCartService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/shopping-carts")
public class ShoppingCartController extends BaseCrudController<ShoppingCart> {

    public ShoppingCartController(ShoppingCartService service) {
        super(service);
    }
}
