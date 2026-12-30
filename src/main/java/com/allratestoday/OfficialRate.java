package com.allratestoday;

import java.math.BigDecimal;

/** One official rate: 1 unit of the base currency equals {@link #getValue()} units of the quote currency. */
public final class OfficialRate {
    private String base;
    private String quote;
    private String type;
    private BigDecimal value;

    OfficialRate() {}

    /** @return base currency code */
    public String getBase() { return base; }

    /** @return quote currency code */
    public String getQuote() { return quote; }

    /** @return rate type, for example reference, buy or sell */
    public String getType() { return type; }

    /** @return the rate */
    public BigDecimal getValue() { return value; }
}
