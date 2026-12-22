package app;

import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.schabi.newpipe.extractor.*;
import org.schabi.newpipe.extractor.downloader.*;
import org.schabi.newpipe.extractor.exceptions.*;
import org.schabi.newpipe.extractor.stream.*;

public class Main {
    static class DL extends Downloader {
        @Override
        public Response execute(Request request) throws IOException, ReCaptchaException {
            HttpURLConnection conn = (HttpURLConnection) new URL(request.url()).openConnection();
            conn.setRequestMethod(request.httpMethod());
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            for (Map.Entry<String, List<String>> e : request.headers().entrySet()) {
                for (String v : e.getValue()) conn.addRequestProperty(e.getKey(), v);
            }
            if (request.dataToSend() != null) {
                conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream()) { os.write(request.dataToSend()); }
            }
            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String body = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Map<String, List<String>> headers = new HashMap<>();
            conn.getHeaderFields().forEach((k, v) -> { if (k != null) headers.put(k, v); });
            return new Response(code, conn.getResponseMessage(), headers, body, conn.getURL().toString());
        }
    }

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static void main(String[] args) throws Exception {
        NewPipe.init(new DL());
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/streams/", ex -> {
            String id = ex.getRequestURI().getPath().substring("/streams/".length());
            String json;
            int status = 200;
            try {
                StreamInfo info = StreamInfo.getInfo(ServiceList.YouTube,
                        "https://www.youtube.com/watch?v=" + id);
                StringBuilder sb = new StringBuilder("{\"audioStreams\":[");
                boolean first = true;
                for (AudioStream a : info.getAudioStreams()) {
                    if (!first) sb.append(",");
                    first = false;
                    sb.append("{\"url\":\"").append(esc(a.getContent()))
                      .append("\",\"format\":\"").append(a.getFormat())
                      .append("\",\"bitrate\":").append(a.getAverageBitrate())
                      .append("}");
                }
                json = sb.append("]}").toString();
            } catch (Exception e) {
                status = 502;
                json = "{\"error\":\"" + esc(String.valueOf(e)) + "\"}";
                System.out.println("extract failed " + id + ": " + e);
            }
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(status, body.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(body); }
        });
        server.createContext("/health", ex -> {
            byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, body.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(body); }
        });
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.start();
        System.out.println("listening on " + port);
    }
}
