package com.example.campuscarpool.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class AmapUtil {

    @Value("${amap.key:}")
    private String amapKey;

    @Value("${amap.web-key:}")
    private String amapWebKey;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取距离和预计时间
     */
    public DistanceInfo getDistance(String fromPlace, String toPlace) {
        if (amapKey == null || amapKey.isEmpty()) {
            System.out.println("高德Key为空，无法获取距离");
            return null;
        }
        try {
            // 1. 获取起点坐标
            String fromCoord = getCoordinate(fromPlace);
            // 2. 获取终点坐标
            String toCoord = getCoordinate(toPlace);

            if (fromCoord == null || toCoord == null) {
                System.out.println("获取坐标失败");
                return null;
            }

            // 3. 计算距离
            String url = "https://restapi.amap.com/v3/direction/driving?key=" + amapKey +
                    "&origin=" + fromCoord + "&destination=" + toCoord +
                    "&extensions=base";

            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);

            java.io.InputStream inputStream = conn.getInputStream();
            String result = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            JsonNode root = objectMapper.readTree(result);
            if (root.get("status").asInt() == 1) {
                JsonNode route = root.get("route").get("paths").get(0);
                String distance = route.get("distance").asText();
                String duration = route.get("duration").asText();
                return new DistanceInfo(formatDistance(distance), formatDuration(duration));
            } else {
                System.out.println("距离API错误: " + root.get("info").asText());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 获取地点坐标（经纬度）
     */
    private String getCoordinate(String address) {
        try {
            String encoded = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String url = "https://restapi.amap.com/v3/geocode/geo?key=" + amapKey +
                    "&address=" + encoded + "&output=JSON";

            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);

            java.io.InputStream inputStream = conn.getInputStream();
            String result = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            JsonNode root = objectMapper.readTree(result);
            if (root.get("status").asInt() == 1) {
                JsonNode geocodes = root.get("geocodes");
                if (geocodes != null && geocodes.size() > 0) {
                    return geocodes.get(0).get("location").asText();
                }
            } else {
                System.out.println("地理编码API错误: " + root.get("info").asText());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 获取静态地图URL
     */
    public String getStaticMapUrl(String fromPlace, String toPlace) {
        if (amapWebKey == null || amapWebKey.isEmpty()) {
            return null;
        }
        try {
            // 先尝试获取坐标
            String fromCoord = getCoordinate(fromPlace);
            String toCoord = getCoordinate(toPlace);

            if (fromCoord != null && toCoord != null) {
                // 使用坐标生成静态地图
                return "https://restapi.amap.com/v3/staticmap?key=" + amapWebKey +
                        "&markers=mid,0xFF0000,A:" + fromCoord +
                        "&markers=mid,0x00FF00,B:" + toCoord +
                        "&size=800*400&zoom=12&scale=2";
            } else {
                // 备用方案：使用地名
                String fromEncoded = URLEncoder.encode(fromPlace, StandardCharsets.UTF_8);
                String toEncoded = URLEncoder.encode(toPlace, StandardCharsets.UTF_8);
                return "https://restapi.amap.com/v3/staticmap?key=" + amapWebKey +
                        "&markers=mid,0xFF0000,A:" + fromEncoded +
                        "&markers=mid,0x00FF00,B:" + toEncoded +
                        "&size=800*400&zoom=12";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private String formatDistance(String meters) {
        try {
            double m = Double.parseDouble(meters);
            if (m >= 1000) {
                return String.format("%.1fkm", m / 1000);
            }
            return (int) m + "m";
        } catch (Exception e) {
            return meters + "m";
        }
    }

    private String formatDuration(String seconds) {
        try {
            int s = Integer.parseInt(seconds);
            int hours = s / 3600;
            int minutes = (s % 3600) / 60;
            if (hours > 0) {
                return hours + "小时" + (minutes > 0 ? minutes + "分钟" : "");
            }
            return minutes + "分钟";
        } catch (Exception e) {
            return seconds + "秒";
        }
    }

    public static class DistanceInfo {
        public String distance;
        public String duration;

        public DistanceInfo(String distance, String duration) {
            this.distance = distance;
            this.duration = duration;
        }
    }
}