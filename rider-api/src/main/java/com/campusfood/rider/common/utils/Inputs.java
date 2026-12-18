package com.campusfood.rider.common.utils;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 请求参数基础校验工具。 */
public final class Inputs {
    private Inputs() {
    }

    public static String required(String value, int max, String label) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty() || text.length() > max) {
            throw invalid("请检查" + label);
        }
        return text;
    }

    public static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
