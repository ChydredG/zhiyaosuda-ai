package com.medicine.cloud.aichat.dto;

/** 会话、用户、坐席、当前状态及角色均从服务端取得。 */
public class ReceptionCommand {
    public String requestId;
    public String action;
    public Long ticketId;
    public String target;
    public String purpose;
    public boolean confirmed;
    public boolean share;
    public String text;
}
