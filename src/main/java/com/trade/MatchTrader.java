package com.trade;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class MatchTrader {
    private static final Properties CONFIG = loadConfig();
    private static String MatchTraderURL = "https://mtr.goatfundedtrader.com/mtr-api/";
    private static Properties loadConfig() {
        Properties props = new Properties();
        try (InputStream in = MatchTrader.class.getClassLoader().getResourceAsStream("com/trade/config/config.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            // swallow or rethrow as needed; keep props empty so getProperty returns null
        }
        return props;
    }
    public static List<String[]> OHLC() throws IOException {
        String interval="M15";
        OkHttpClient client = new OkHttpClient();
        List<String[]> candles = new ArrayList<>();
        boolean success = false;
        
        while (!success) {
            String systemUuid = CONFIG.getProperty("systemUuid");
            String tradingApiToken = CONFIG.getProperty("tradingApiToken");
            String cookie = CONFIG.getProperty("Cookie");

            String url = MatchTraderURL + systemUuid + "/candles?symbol=BTCUSD.x&interval=" + interval;

            Request request = new Request.Builder()
            .url(url)
            .get()
            .addHeader("Auth-trading-api", tradingApiToken)
            .addHeader("Cookie", cookie)
            .build();
            
            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                    ObjectMapper objectMapper = new ObjectMapper();
                    JsonNode rootNode = objectMapper.readTree(response.body().string());
                    JsonNode candlesArray = rootNode.get("candles");
                    
                    for (JsonNode candleNode : candlesArray) {
                        String[] ohlc = new String[5];
                        ohlc[0] = candleNode.get("time").toString();
                        ohlc[1] = candleNode.get("open").toString();
                        ohlc[2] = candleNode.get("high").toString();
                        ohlc[3] = candleNode.get("low").toString();
                        ohlc[4] = candleNode.get("close").toString();
                        candles.add(ohlc);
                    }
                    success = true;
                }
                if (!success) login();
            }
        }
        return candles;
    }
}
