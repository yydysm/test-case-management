package com.projectmanage.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应对象
 *
 * @param <T> 响应数据类型
 */
@Data
public class Result<T> implements Serializable {

    /** 响应状态码 */
    private Integer code;

    /** 响应消息 */
    private String message;

    /** 响应数据 */
    private T data;

    // -------------------- 状态码常量 --------------------
    public static final int SUCCESS_CODE = 200;
    public static final int FAIL_CODE    = 500;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN    = 403;
    public static final int NOT_FOUND    = 404;
    public static final int BAD_REQUEST  = 400;

    private Result() {}

    private Result(Integer code, String message, T data) {
        this.code    = code;
        this.message = message;
        this.data    = data;
    }

    // -------------------- 成功响应 --------------------

    /** 成功（无数据） */
    public static <T> Result<T> success() {
        return new Result<>(SUCCESS_CODE, "操作成功", null);
    }

    /** 成功（带数据） */
    public static <T> Result<T> success(T data) {
        return new Result<>(SUCCESS_CODE, "操作成功", data);
    }

    /** 成功（自定义消息） */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(SUCCESS_CODE, message, data);
    }

    // -------------------- 失败响应 --------------------

    /** 失败（默认消息） */
    public static <T> Result<T> fail() {
        return new Result<>(FAIL_CODE, "操作失败", null);
    }

    /** 失败（自定义消息） */
    public static <T> Result<T> fail(String message) {
        return new Result<>(FAIL_CODE, message, null);
    }

    /** 失败（自定义状态码和消息） */
    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    /** 未认证 */
    public static <T> Result<T> unauthorized(String message) {
        return new Result<>(UNAUTHORIZED, message, null);
    }

    /** 无权限 */
    public static <T> Result<T> forbidden(String message) {
        return new Result<>(FORBIDDEN, message, null);
    }

    // -------------------- 判断方法 --------------------

    /** 是否成功 */
    public boolean isSuccess() {
        return this.code != null && this.code == SUCCESS_CODE;
    }
}
