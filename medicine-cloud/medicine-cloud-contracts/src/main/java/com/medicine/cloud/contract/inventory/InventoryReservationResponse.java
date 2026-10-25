package com.medicine.cloud.contract.inventory;

public class InventoryReservationResponse {
    private String reservationNo;
    private String businessKey;
    private String status;

    public InventoryReservationResponse() {
    }

    public InventoryReservationResponse(String reservationNo, String businessKey, String status) {
        this.reservationNo = reservationNo;
        this.businessKey = businessKey;
        this.status = status;
    }

    public String getReservationNo() { return reservationNo; }
    public void setReservationNo(String reservationNo) { this.reservationNo = reservationNo; }
    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
