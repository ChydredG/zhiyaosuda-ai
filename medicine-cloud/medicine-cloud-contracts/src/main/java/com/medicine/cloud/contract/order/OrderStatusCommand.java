package com.medicine.cloud.contract.order;

import javax.validation.constraints.NotBlank;

public class OrderStatusCommand {
    @NotBlank
    private String status;
    private String deliveryStatus;
    private Long riderId;
    private boolean clearRider;
    private String reason;

    public OrderStatusCommand() {
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public Long getRiderId() { return riderId; }
    public void setRiderId(Long riderId) { this.riderId = riderId; }
    public boolean isClearRider() { return clearRider; }
    public void setClearRider(boolean clearRider) { this.clearRider = clearRider; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
