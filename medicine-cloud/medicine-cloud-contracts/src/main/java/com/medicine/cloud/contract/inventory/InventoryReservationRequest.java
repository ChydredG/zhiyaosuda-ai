package com.medicine.cloud.contract.inventory;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

public class InventoryReservationRequest {
    @NotNull
    private String businessKey;
    @Valid
    @NotEmpty
    private List<InventoryLine> lines = new ArrayList<InventoryLine>();

    public InventoryReservationRequest() {
    }

    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }
    public List<InventoryLine> getLines() { return lines; }
    public void setLines(List<InventoryLine> lines) { this.lines = lines; }
}
