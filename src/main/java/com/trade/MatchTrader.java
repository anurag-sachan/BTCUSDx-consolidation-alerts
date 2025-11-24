package com.trade;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import java.io.FileOutputStream;
import java.net.URL;
import java.net.URISyntaxException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MatchTrader {
    private static final Properties CONFIG = loadConfig();
    private static String MatchTraderURL = "https://mtr.gooeytrade.com/mtr-api/";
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

    public static void login() throws IOException {
        OkHttpClient client = new OkHttpClient();
        MediaType mediaType = MediaType.parse("application/json");

        String json = "{"
            + "\"email\": \"demo+FTP@fundedtradingplus.com\","
            + "\"password\": \"FTPNewPW2023!F$\","
            + "\"partnerId\": \"1\""
            + "}";
        
        RequestBody body = RequestBody.create(mediaType, json);
        Request request = new Request.Builder()
            .url("https://mtr.gooeytrade.com/mtr-core-edge/login")
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build();

        String mainToken = "";
        String systemUuid = "";
        String tradingApiToken = "";

        try (Response response = client.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                String responseBody = response.body().string();
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode rootNode = objectMapper.readTree(responseBody);
                
                mainToken = rootNode.get("token").asText();
                JsonNode tradingAccounts = rootNode.get("tradingAccounts");
                
                for (JsonNode account : tradingAccounts) {
                    if (account.get("tradingAccountId").asText().equals("10445")) {
                        systemUuid = account.get("offer").get("system").get("uuid").asText();
                        tradingApiToken = account.get("tradingApiToken").asText();
                        break;
                    }
                }
            }
        }

        // update in-memory config so other methods (e.g., OHLC) read latest values
        if (tradingApiToken != null) CONFIG.setProperty("tradingApiToken", tradingApiToken);
        if (mainToken != null) CONFIG.setProperty("Cookie", "co-auth=" + mainToken);
        if (systemUuid != null) CONFIG.setProperty("systemUuid", systemUuid);

        // try to persist back to the classpath properties file when it's available as a regular file
        // try {
        //     URL resourceUrl = MatchTrader.class.getClassLoader().getResource("com/trade/config/config.properties");
        //     if (resourceUrl != null && "file".equals(resourceUrl.getProtocol())) {
        //         try (FileOutputStream out = new FileOutputStream(new java.io.File(resourceUrl.toURI()))) {
        //             CONFIG.store(out, "Updated by MatchTrader.login()");
        //         }
        //     }
        // } catch (IOException | URISyntaxException e) {
        //     // ignore persistence errors; the in-memory CONFIG still contains the values
        // }

        // additionally, when running from the project directory (local development),
        // also try to update the source properties file under src so the change is visible
        // in the repository files (useful during development).
        try {
            String userDir = System.getProperty("user.dir");
            java.io.File srcProps = new java.io.File(userDir, "src/main/java/com/trade/config/config.properties");
            if (srcProps.exists() && srcProps.canWrite()) {
                try (FileOutputStream out = new FileOutputStream(srcProps)) {
                    CONFIG.store(out, "Updated by MatchTrader.login()");
                }
            }
        } catch (IOException ignored) {
            // ignore - best-effort only
        }
    }

    public List<String[]> OHLC() throws IOException {
        String interval="M15";
        OkHttpClient client = new OkHttpClient();
        List<String[]> candles = new ArrayList<>();
        boolean success = false;
        
        while (!success) {
            String systemUuid = CONFIG.getProperty("systemUuid");
            String tradingApiToken = CONFIG.getProperty("tradingApiToken");
            String cookie = CONFIG.getProperty("Cookie");

            String url = MatchTraderURL + systemUuid + "/candles?symbol=BTCUSD&interval=" + interval;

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

                    if (candlesArray != null && candlesArray.isArray()) {
                        int len = candlesArray.size();
                        int start = Math.max(0, len - 2);
                        for (int i = start; i < len; i++) {
                            JsonNode candleNode = candlesArray.get(i);
                            String[] ohlc = new String[2];
                            ohlc[0] = candleNode.get("low").toString();
                            ohlc[1] = candleNode.get("high").toString();
                            candles.add(ohlc);
                        }
                    }
                    success = true;
                }
                if (!success) login();
            }
        }
        return candles;
    }
}
