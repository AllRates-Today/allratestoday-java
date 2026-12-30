package com.allratestoday;

import com.google.gson.annotations.SerializedName;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** The latest official table of one central bank or tax authority. */
public final class OfficialTable {
    private String bank;
    @SerializedName("rate_date")
    private String rateDate;
    private boolean stale;
    private List<OfficialRate> rates;

    OfficialTable() {}

    /** @return source code, for example ecb */
    public String getBank() { return bank; }

    /** @return official date of the rates */
    public LocalDate getRateDate() { return LocalDate.parse(rateDate); }

    /** @return true when the table is older than expected */
    public boolean isStale() { return stale; }

    /** @return all rates in the table */
    public List<OfficialRate> getRates() {
        return rates == null ? Collections.emptyList() : Collections.unmodifiableList(rates);
    }

    /**
     * Finds the first rate for a quote currency.
     *
     * @param quote currency code, for example USD
     * @return the rate, or empty when the table does not have it
     */
    public Optional<OfficialRate> find(String quote) {
        return getRates().stream().filter(r -> r.getQuote().equalsIgnoreCase(quote)).findFirst();
    }
}
