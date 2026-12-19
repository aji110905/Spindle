package top.ajitech.spindle.util;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import top.ajitech.spindle.publish.modrinth.ModrinthClient;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

public final class HttpUtil {
    private HttpUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .build();
    private static final String USER_AGENT = "aji/spindle-plugin/" + resolvePluginVersion() + " (Gradle plugin)";

    private static String resolvePluginVersion() {
        try (InputStream in = ModrinthClient.class.getResourceAsStream("plugin-version.properties")) {
            if (in == null) {
                return "unknown";
            }
            Properties properties = new Properties();
            properties.load(in);
            return properties.getProperty("version", "unknown");
        } catch (IOException e) {
            return "unknown";
        }
    }

    public static Response execute(Request.Builder builder) throws IOException {
        return CLIENT.newCall(builder.header("User-Agent", USER_AGENT).build()).execute();
    }
}
