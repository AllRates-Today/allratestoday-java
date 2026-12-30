package com.allratestoday;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** One mid-market rate. */
public final class MarketRate {
    private String source;
    private String target;
    private BigDecimal rate;
    private String time;

    MarketRate() {}

    /** @return source currency code */
    public String getSource() { return source; }

    /** @return target currency code */
    public String getTarget() { return target; }

    /** @return units of target for 1 unit of source */
    public BigDecimal getRate() { return rate; }

    /** @return time of the rate */
    public OffsetDateTime getTime() { return AllRatesTodayClient.parseTime(time); }
}
