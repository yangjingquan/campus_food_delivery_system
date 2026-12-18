package com.campusfood.merchant.common.exception;

/** 商鹏云打印调用异常，区分明确失败与结果待确认。 */
public final class PrintException extends RuntimeException {
    private final boolean uncertain;

    public PrintException(String message, boolean uncertain) {
        super(message);
        this.uncertain = uncertain;
    }

    public boolean uncertain() {
        return uncertain;
    }
}
