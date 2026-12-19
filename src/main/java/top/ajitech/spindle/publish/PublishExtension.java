package top.ajitech.spindle.publish;

import javax.inject.Inject;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.Action;
import top.ajitech.spindle.publish.github.GithubExtension;
import top.ajitech.spindle.publish.modrinth.ModrinthExtension;

public class PublishExtension {
    private String modName;
    private String changelog;

    private final ModrinthExtension modrinth;
    private final GithubExtension github;

    @Inject
    public PublishExtension(ObjectFactory objects) {
        this.modrinth = objects.newInstance(ModrinthExtension.class);
        this.github = objects.newInstance(GithubExtension.class);
    }

    public String getModName() {
        return modName;
    }

    public void setModName(String modName) {
        this.modName = modName;
    }

    public String getChangelog() {
        return changelog;
    }

    public void setChangelog(String changelog) {
        this.changelog = changelog;
    }

    public ModrinthExtension getModrinth() {
        return modrinth;
    }

    public GithubExtension getGithub() {
        return github;
    }

    public void modrinth(Action<? super ModrinthExtension> action) {
        action.execute(modrinth);
    }

    public void github(Action<? super GithubExtension> action) {
        action.execute(github);
    }
}
