package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.vo.ShoppingCartVO;
import com.medicine.service.ShoppingCartService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/shopping-carts")
public class ShoppingCartController extends BaseReadOnlyController<ShoppingCart, ShoppingCartVO> {

    public ShoppingCartController(ShoppingCartService service) {
        super(service, ShoppingCartVO.class);
    }
}
