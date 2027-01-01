# AllRatesToday for Java

Official exchange rates from central banks and tax authorities, plus mid-market rates for 160+ currencies.

Java 11 or later.

```xml
<dependency>
  <groupId>com.allratestoday</groupId>
  <artifactId>allratestoday</artifactId>
  <version>1.0.1</version>
</dependency>
```

## Official rates

```java
AllRatesTodayClient client = new AllRatesTodayClient();
OfficialTable ecb = client.getOfficialRates("ecb");
System.out.println(ecb.getRateDate() + ": 1 EUR = " + ecb.find("USD").orElseThrow().getValue() + " USD");
```

Some sources, such as HMRC, need an API key. See the [full list of sources](https://allratestoday.com/central-bank-rates-api/).

## Mid-market rates

These need an API key. [Get a free API key](https://allratestoday.com/register).

```java
AllRatesTodayClient client = new AllRatesTodayClient("YOUR_API_KEY");
MarketRate rate = client.getRate("USD", "EUR");
System.out.println(new BigDecimal("100").multiply(rate.getRate()));
```

Rates are `BigDecimal`. API errors throw `AllRatesTodayException` (an `IOException`) with the HTTP status code.

If you show rates from the Open API on a public page, add a visible link to AllRatesToday. See the [terms](https://allratestoday.com/terms/#attribution).

MIT license. [API documentation](https://allratestoday.com/docs/)

<sub>AllRatesToday is a trading name of ALLRATESTODAY LIMITED, registered in England and Wales, company number 17660007.</sub>
