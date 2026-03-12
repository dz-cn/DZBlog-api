package dz.cn.util;

import lombok.Getter;

@Getter
public class Result<T> {
    // 状态码
    private final Integer code;
    // 提示信息
    private final String msg;
    // 数据
    private T data;


    /**
     * Http 状态码
    */
    public static final Result<?> OK = new Result<>(200,"请求成功");
    public static final Result<?> CREATED = new Result<>(201,"资源创建成功");
    public static final Result<?> ACCEPTED = new Result<>(202,"请求已受理");
    public static final Result<?> NO_CONTENT = new Result<>(204,"请求处理成功，无返回内容");

    public static final Result<?> BAD_REQUEST = new Result<>(400,"请求无效或参数错误");
    public static final Result<?> UNAUTHORIZED = new Result<>(401,"未授权或登录失效");
    public static final Result<?> FORBIDDEN = new Result<>(403,"禁止访问");
    public static final Result<?> NOT_FOUND = new Result<>(404,"资源未找到");
    public static final Result<?> METHOD_NOT_ALLOWED = new Result<>(405,"请求方法不被允许");
    public static final Result<?> CONFLICT = new Result<>(409,"资源冲突");
    public static final Result<?> SERVICE_BUSY = new Result<>(429,"服务器繁忙，请稍后重试");

    public static final Result<?> SERVICE_ERROR = new Result<>(500,"服务器内部错误");
    public static final Result<?> BAD_GATEWAY = new Result<>(502,"网关错误");
    public static final Result<?> SERVICE_UNAVAILABLE = new Result<>(503,"服务暂时不可用");
    public static final Result<?> GATEWAY_TIMEOUT = new Result<>(504,"网关超时");


    private Result(Integer code, String message) {
        this.code = code;
        this.msg = message;
    }

    private Result(Integer code, String message, T data) {
        this.code = code;
        this.msg = message;
        this.data = data;
    }

    public <K> Result<K> data(K data) {
        return new Result<>(this.code,this.msg,data);
    }

    /**
     * 单独修改提示信息
     */
    public Result<T> msg(String message) {
        return new Result<>(this.code, message);
    }

    @Override
    public String toString() {
        return "Result{" +
                "code=" + code +
                ", msg='" + msg + '\'' +
                ", data=" + data +
                '}';
    }
}
