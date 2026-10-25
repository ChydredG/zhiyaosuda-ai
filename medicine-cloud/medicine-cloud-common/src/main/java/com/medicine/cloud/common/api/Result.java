package com.medicine.cloud.common.api;

/** Stable response envelope shared by gateway-facing services. */
public class Result<T> {
    private int code;
    private String message;
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> success(T data) {
        return new Result<T>(1, "success", data);
    }

    public static Result<Void> success() {
        return new Result<Void>(1, "success", null);
    }

    public static Result<Void> failure(String message) {
        return new Result<Void>(0, message, null);
    }

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }

}
