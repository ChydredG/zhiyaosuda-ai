package com.medicine.cloud.dashboard.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.dashboard.client.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {
    private final AccountStatsClient account;
    private final CatalogStatsClient catalog;
    private final InventoryStatsClient inventory;
    private final OrderStatsClient order;
    private final DeliveryStatsClient delivery;
    private final AiStatsClient ai;

    public DashboardController(AccountStatsClient account, CatalogStatsClient catalog,
                               InventoryStatsClient inventory, OrderStatsClient order,
                               DeliveryStatsClient delivery, AiStatsClient ai) {
        this.account = account; this.catalog = catalog; this.inventory = inventory;
        this.order = order; this.delivery = delivery; this.ai = ai;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<String> unavailable = new ArrayList<String>();
        merge("account", account::stats, result, unavailable);
        merge("catalog", catalog::stats, result, unavailable);
        merge("inventory", inventory::stats, result, unavailable);
        merge("order", order::stats, result, unavailable);
        merge("delivery", delivery::stats, result, unavailable);
        merge("ai-chat", ai::stats, result, unavailable);
        result.put("unavailableServices", unavailable);
        return Result.success(result);
    }

    private void merge(String name, Supplier<Map<String, Object>> supplier,
                       Map<String, Object> target, List<String> unavailable) {
        try { target.putAll(supplier.get()); }
        catch (Exception exception) { unavailable.add(name); }
    }
}
