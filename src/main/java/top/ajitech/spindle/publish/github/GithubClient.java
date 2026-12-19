package top.ajitech.spindle.publish.github;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.gradle.api.GradleException;
import top.ajitech.spindle.util.HttpUtil;
import top.ajitech.spindle.util.StringUtil;


public class GithubClient {

    public static final String API_BASE_URL = "https://api.github.com/";

    /** GitHub 当前推荐的稳定 API 版本。 */
    public static final String API_VERSION = "2026-03-10";

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json");
    private static final MediaType JAR_MEDIA_TYPE = MediaType.parse("application/java-archive");

    private final String token;

    public GithubClient(String token) {
        this.token = token;
    }

    /**
     * 创建 Release，返回新 Release 的 ID。
     *
     * <p>若 {@code tag_name} 已存在，GitHub 会返回 422，错误将原样透出终止任务。
     */
    public String createRelease(ReleaseRequest request) {
        //组装请求 JSON
        JsonObject data = new JsonObject();
        data.addProperty("tag_name", request.tagName());
        data.addProperty("name", request.name());
        //draft 固定为 false，不可配置
        data.addProperty("draft", false);
        data.addProperty("prerelease", request.prerelease());
        data.addProperty("make_latest", request.makeLatest());

        //body 仅当配置时发送
        if (!StringUtil.isEmpty(request.body())) {
            data.addProperty("body", request.body());
        }
        //target_commitish 仅当配置时发送，未配置交由 GitHub 使用默认分支
        if (!StringUtil.isEmpty(request.targetCommitish())) {
            data.addProperty("target_commitish", request.targetCommitish());
        }

        //构建请求
        RequestBody body = RequestBody.create(data.toString(), JSON_MEDIA_TYPE);
        Request.Builder httpRequest = new Request.Builder()
                .url(API_BASE_URL + "repos/" + request.owner() + "/" + request.repo() + "/releases")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .post(body);

        //发送请求并解析响应，返回新 Release 的 ID
        String responseBody = execute(httpRequest, "Creating GitHub release " + request.tagName());
        return JsonParser.parseString(responseBody).getAsJsonObject().get("id").getAsString();
    }

    /**
     * 向指定 Release 上传一个资产（asset）。
     */
    public void uploadAsset(String owner, String repo, String releaseId, File file) {
        //构建 multipart 请求体，字段名固定为 asset
        RequestBody fileBody = RequestBody.create(file, JAR_MEDIA_TYPE);
        MultipartBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("asset", file.getName(), fileBody)
                .build();

        Request.Builder httpRequest = new Request.Builder()
                .url(API_BASE_URL + "repos/" + owner + "/" + repo + "/releases/" + releaseId + "/assets")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", API_VERSION)
                .post(body);

        execute(httpRequest, "Uploading asset " + file.getName());
    }

    private String execute(Request.Builder request, String description) {
        try (Response response = HttpUtil.execute(request)) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new GradleException(description + " failed: HTTP " + response.code() + "\nResponse body: " + responseBody);
            }
            return responseBody;
        } catch (IOException e) {
            throw new GradleException(description + " failed: network error - " + e.getMessage(), e);
        }
    }

    public record ReleaseRequest(
            String owner,
            String repo,
            String name,
            String tagName,
            String body,
            boolean prerelease,
            String makeLatest,
            String targetCommitish
    ) {
    }
}
