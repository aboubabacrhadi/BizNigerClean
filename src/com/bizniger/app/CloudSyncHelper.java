package com.bizniger.app;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class CloudSyncHelper {

    public static final String DB_URL = "https://bizniger-175ef-default-rtdb.europe-west1.firebasedatabase.app";

    public interface DataCallback {
        void onSuccess(List<JSONObject> items);
        void onError(String errorMessage);
    }

    public interface ActionCallback {
        void onSuccess(String response);
        void onError(String errorMessage);
    }

    public static void pushItem(final String node, final String key, final JSONObject data, final ActionCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String safeKey = (key == null || key.trim().isEmpty())
                            ? String.valueOf(System.currentTimeMillis())
                            : key.trim().replaceAll("[.#$\\[\\]/]", "_");
                    String encodedKey = URLEncoder.encode(safeKey, "UTF-8");
                    String endpoint = DB_URL + "/" + node + "/" + encodedKey + ".json";
                    String result = request("PUT", endpoint, data.toString());
                    if (callback != null) {
                        callback.onSuccess(result);
                    }
                } catch (Exception e) {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                }
            }
        }).start();
    }

    public static void addReaction(final String targetNode, final String targetKey, final JSONObject reactionData, final ActionCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String safeKey = targetKey.trim().replaceAll("[.#$\\[\\]/]", "_");
                    String encodedKey = URLEncoder.encode(safeKey, "UTF-8");
                    String endpoint = DB_URL + "/" + targetNode + "/" + encodedKey + "/reactions.json";
                    String result = request("POST", endpoint, reactionData.toString());
                    if (callback != null) {
                        callback.onSuccess(result);
                    }
                } catch (Exception e) {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                }
            }
        }).start();
    }

    public static void fetchItems(final String node, final DataCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String endpoint = DB_URL + "/" + node + ".json";
                    String raw = request("GET", endpoint, null);
                    List<JSONObject> list = new ArrayList<>();
                    if (raw != null && !raw.equals("null") && !raw.trim().isEmpty()) {
                        JSONObject root = new JSONObject(raw);
                        Iterator<String> keys = root.keys();
                        while (keys.hasNext()) {
                            String k = keys.next();
                            Object val = root.get(k);
                            if (val instanceof JSONObject) {
                                JSONObject obj = (JSONObject) val;
                                if (!obj.has("cloudId")) {
                                    obj.put("cloudId", k);
                                }
                                list.add(obj);
                            }
                        }
                    }
                    if (callback != null) {
                        callback.onSuccess(list);
                    }
                } catch (Exception e) {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                }
            }
        }).start();
    }

    public static JSONArray extractReactions(JSONObject item) {
        if (item != null && item.has("reactions") && item.opt("reactions") instanceof JSONObject) {
            JSONObject rxMap = item.optJSONObject("reactions");
            JSONArray arr = new JSONArray();
            Iterator<String> keys = rxMap.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object v = rxMap.opt(k);
                if (v instanceof JSONObject) {
                    arr.put(v);
                }
            }
            return arr;
        }
        return new JSONArray();
    }

    private static String request(String method, String urlString, String body) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Accept", "application/json");
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
            }
            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (stream != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                }
            }
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code + ": " + sb.toString());
            }
            return sb.toString();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static void deleteItemByMatch(final String node, final String matchTitle, final ActionCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String target = (matchTitle != null) ? matchTitle.trim().toLowerCase() : "";
                    String endpoint = DB_URL + "/" + node + ".json";
                    String raw = request("GET", endpoint, null);
                    int deletedCount = 0;
                    if (raw != null && !raw.equals("null") && !raw.trim().isEmpty()) {
                        JSONObject root = new JSONObject(raw);
                        Iterator<String> keys = root.keys();
                        java.util.List<String> toDelete = new ArrayList<>();
                        while (keys.hasNext()) {
                            String k = keys.next();
                            Object val = root.get(k);
                            boolean shouldDelete = k.trim().toLowerCase().equals(target);
                            if (!shouldDelete && val instanceof JSONObject && !target.isEmpty()) {
                                JSONObject obj = (JSONObject) val;
                                String t = obj.optString("title", "").trim().toLowerCase();
                                String n = obj.optString("name", "").trim().toLowerCase();
                                String cid = obj.optString("cloudId", "").trim().toLowerCase();
                                if (target.equals(t) || target.equals(n) || target.equals(cid)
                                        || (!t.isEmpty() && (t.contains(target) || target.contains(t)))
                                        || (!n.isEmpty() && (n.contains(target) || target.contains(n)))) {
                                    shouldDelete = true;
                                }
                            }
                            if (shouldDelete) {
                                toDelete.add(k);
                            }
                        }
                        for (String k : toDelete) {
                            String encodedKey = URLEncoder.encode(k, "UTF-8");
                            String delUrl = DB_URL + "/" + node + "/" + encodedKey + ".json";
                            request("DELETE", delUrl, null);
                            deletedCount++;
                        }
                    }
                    if (callback != null) {
                        callback.onSuccess("Supprime: " + deletedCount);
                    }
                } catch (Exception e) {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                }
            }
        }).start();
    }

}
