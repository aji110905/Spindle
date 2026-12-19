package top.ajitech.spindle.publish;

import org.gradle.api.GradleException;
import top.ajitech.spindle.entry.ParsedArtifact;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ArtifactScanner {
    private final File directory;

    public ArtifactScanner(File directory) {
        this.directory = directory;
    }

    public List<ParsedArtifact> scan() {
        // 文件存在且是目录
        if (!directory.exists()) {
            throw new GradleException("File path does not exist: " + directory.getAbsolutePath());
        }
        if (!directory.isDirectory()) {
            throw new GradleException("File path is not a directory: " + directory.getAbsolutePath());
        }

        //
        File[] entries = directory.listFiles();
        if (entries == null) {
            entries = new File[0];
        }

        // 分别收集文件夹、不符合命名规则的文件和符合命名规则的文件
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

        // 校验文件夹和不符合命名规则的文件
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

        // 校验是否存在符合命名规则的文件
        if (artifacts.isEmpty()) {
            throw new GradleException("No file matching the naming rule (" + ParsedArtifact.FILE_NAME_PATTERN + ") was found under path " + directory.getAbsolutePath() + ".");
        }

        // 校验所有文件的 ModVersion 必须一致
        String modVersion = artifacts.get(0).getModVersion();
        for (ParsedArtifact artifact : artifacts) {
            if (!modVersion.equals(artifact.getModVersion())) {
                throw new GradleException("All files must have the same ModVersion, but found \"" + modVersion + "\" and \"" + artifact.getModVersion() + "\" (file: " + artifact.getFile().getName() + ").");
            }
        }

        return artifacts;
    }
}
