package com.medicine.common.result;

import lombok.Data;

import java.io.Serializable;

@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer code;
    private String errorCode;
    private String message;
    private T data;

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<T>();
        result.setCode(1);
        result.setMessage("success");
        result.setData(data);
        return result;
    }

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> error(String message) {
        return error("BUSINESS_ERROR", message);
    }

    public static <T> Result<T> error(String errorCode, String message) {
        Result<T> result = new Result<T>();
        result.setCode(0);
        result.setErrorCode(errorCode);
        result.setMessage(message);
        return result;
    }

}
