package top.ajitech.spindle.publish.github;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;
import top.ajitech.spindle.entry.ParsedArtifact;
import top.ajitech.spindle.util.StringUtil;

@DisableCachingByDefault(because = "The publish task performs network requests, so its results cannot be cached")
public class PublishToGithubTask extends DefaultTask {
    private final Property<String> modName;
    private final Property<String> owner;
    private final Property<String> repo;
    private final Property<String> token;
    private final Property<String> tagTemplate;
    private final Property<GithubLabel> label;
    private final Property<String> targetCommitish;
    private final Property<String> changelog;
    private final Property<String> fileDirectory;
    private final DirectoryProperty projectDirectory;

    @Inject
    public PublishToGithubTask(ObjectFactory objects) {
        this.modName = objects.property(String.class);
        this.owner = objects.property(String.class);
        this.repo = objects.property(String.class);
        this.token = objects.property(String.class);
        this.tagTemplate = objects.property(String.class);
        this.label = objects.property(GithubLabel.class);
        this.targetCommitish = objects.property(String.class);
        this.changelog = objects.property(String.class);
        this.fileDirectory = objects.property(String.class);
        this.projectDirectory = objects.directoryProperty();
        // 发布任务每次都必须真正执行，不做增量跳过。
        getOutputs().upToDateWhen(task -> false);
    }

    @Optional
    @Input
    public Property<String> getModName() {
        return modName;
    }

    @Input
    public Property<String> getOwner() {
        return owner;
    }

    @Input
    public Property<String> getRepo() {
        return repo;
    }

    @Internal
    public Property<String> getToken() {
        return token;
    }

    @Input
    public Property<String> getTagTemplate() {
        return tagTemplate;
    }

    @Input
    public Property<GithubLabel> getLabel() {
        return label;
    }

    @Optional
    @Input
    public Property<String> getTargetCommitish() {
        return targetCommitish;
    }

    @Optional
    @Input
    public Property<String> getChangelog() {
        return changelog;
    }

    @Input
    public Property<String> getFileDirectory() {
        return fileDirectory;
    }

    @Internal
    public DirectoryProperty getProjectDirectory() {
        return projectDirectory;
    }

    @TaskAction
    public void publishToGithub() {
        // 校验必填参数
        String token = requireConfigured(getToken(), "token (GitHub access token)");
        String owner = requireConfigured(getOwner(), "owner (GitHub repository owner)");
        String repo = requireConfigured(getRepo(), "repo (GitHub repository name)");

        // 扫描文件目录，获取待发布文件列表
        File directory = getProjectDirectory().dir(getFileDirectory().get()).get().getAsFile();
        if (!directory.exists()) {
            throw new GradleException("File path does not exist: " + directory.getAbsolutePath());
        }
        if (!directory.isDirectory()) {
            throw new GradleException("File path is not a directory: " + directory.getAbsolutePath());
        }
        File[] entries = directory.listFiles();
        if (entries == null) {
            entries = new File[0];
        }
        List<String> directories = new ArrayList<>();
        List<String> invalidFiles = new ArrayList<>();
        List<ParsedArtifact> artifacts = new ArrayList<>();
        for (File entry : entries) {
            if (entry.isDirectory()) {
                directories.add(entry.getName());
                continue;
            }
            if (!ParsedArtifact.matches(entry.getName())) {
                invalidFiles.add(entry.getName());
                continue;
            }
            artifacts.add(ParsedArtifact.parse(entry));
        }
        boolean directoriesEmpty = directories.isEmpty();
        boolean invalidFilesEmpty = invalidFiles.isEmpty();
        if (!directoriesEmpty || !invalidFilesEmpty) {
            StringBuilder message = new StringBuilder("Validation failed for path " + directory.getAbsolutePath() + ":");
            if (!directoriesEmpty) {
                message.append("\n  Folders are not allowed, but found: ").append(String.join(", ", directories));
            }
            if (!invalidFilesEmpty) {
                message.append("\n  The following files do not match the naming rule ").append(ParsedArtifact.FILE_NAME_PATTERN)
                        .append(": ").append(String.join(", ", invalidFiles));
            }
            throw new GradleException(message.toString());
        }
        if (artifacts.isEmpty()) {
            throw new GradleException("No file matching the naming rule (" + ParsedArtifact.FILE_NAME_PATTERN + ") was found under path " + directory.getAbsolutePath() + ".");
        }

        // 校验所有文件的 ModVersion 必须一致（单 Release 的 tag 与 name 均基于模组版本）
        String modVersion = artifacts.get(0).getModVersion();
        for (ParsedArtifact artifact : artifacts) {
            if (!modVersion.equals(artifact.getModVersion())) {
                throw new GradleException("All files must have the same ModVersion, but found \"" + modVersion + "\" and \"" + artifact.getModVersion() + "\" (file: " + artifact.getFile().getName() + ").");
            }
        }

        // 生成 tag_name：展开 tagTemplate 中的 {version} 占位符
        String tagTemplate = getTagTemplate().getOrElse("v{version}");
        String tagName = tagTemplate.replace("{version}", modVersion);

        // 生成 release 名称：{modName} {modVersion}，未配置 modName 时仅使用 modVersion
        String configuredModName = getModName().getOrNull();
        String name = StringUtil.isEmpty(configuredModName) ? modVersion : configuredModName.trim() + " " + modVersion;

        // label 是 prerelease 与 make_latest 的唯一开关
        GithubLabel githubLabel = getLabel().getOrElse(GithubLabel.LATEST);
        String body = getChangelog().getOrNull();

        // 创建 GitHub 客户端并创建 Release
        GithubClient client = new GithubClient(token);
        GithubClient.ReleaseRequest request = new GithubClient.ReleaseRequest(
                owner,
                repo,
                name,
                tagName,
                body,
                githubLabel.isPrerelease(),
                githubLabel.getMakeLatest(),
                getTargetCommitish().getOrNull()
        );

        getLogger().lifecycle("[spindle] Creating GitHub release {} ({}, label={}).", tagName, name, githubLabel);
        String releaseId = client.createRelease(request);
        getLogger().lifecycle("[spindle] Created GitHub release {}, release Id {}.", tagName, releaseId);

        // 将全部 jar 作为资产上传到该 Release
        int uploaded = 0;
        for (ParsedArtifact artifact : artifacts) {
            getLogger().lifecycle("[spindle] Uploading {} to GitHub release {}.", artifact.getFile().getName(), tagName);
            client.uploadAsset(owner, repo, releaseId, artifact.getFile());
            uploaded++;
        }

        getLogger().lifecycle("[spindle] Done, created GitHub release {} and uploaded {} asset(s).", tagName, uploaded);
    }

    private static String requireConfigured(Property<String> value, String name) {
        String string = value.getOrNull();
        if (StringUtil.isEmpty(string)) {
            throw new GradleException("The required value " + name + " is not configured.");
        }
        return string.trim();
    }
}
