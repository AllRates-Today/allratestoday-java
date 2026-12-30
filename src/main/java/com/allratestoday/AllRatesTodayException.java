package com.allratestoday;

import java.io.IOException;

/** The API answered with an error, or with a body that could not be read. */
public class AllRatesTodayException extends IOException {
    private static final long serialVersionUID = 1L;
    private final int statusCode;

    AllRatesTodayException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    /** @return HTTP status code */
    public int getStatusCode() { return statusCode; }
}
