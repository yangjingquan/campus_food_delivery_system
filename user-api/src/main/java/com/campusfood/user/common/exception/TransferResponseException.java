package com.campusfood.user.common.exception;

/** 微信商家转账上游返回业务拒绝响应时抛出的异常。 */
public final class TransferResponseException extends RuntimeException {
    private final int status;
    private final String code;

    public TransferResponseException(int status, String code) {
        super("HTTP " + status + (code.isEmpty() ? "" : " / " + code));
        this.status = status;
        this.code = code;
    }

    public boolean insufficientFunds() {
        return status == 403 && "NOT_ENOUGH".equals(code);
    }
}
