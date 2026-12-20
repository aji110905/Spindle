package top.ajitech.spindle;

import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import top.ajitech.spindle.publish.github.GithubExtension;
import top.ajitech.spindle.publish.github.PublishToGithubTask;
import top.ajitech.spindle.publish.modrinth.ModrinthExtension;
import top.ajitech.spindle.publish.PublishExtension;
import top.ajitech.spindle.publish.modrinth.PublishToModrinthTask;

public class SpindlePlugin implements Plugin<Project> {
    public static final String EXTENSION_NAME = "spindle";

    public static final String TASK_NAME = "publishToModrinth";
    public static final String GITHUB_TASK_NAME = "publishToGithub";
    public static final String COLLECT_LIBS_TASK_NAME = "collectLibs";
    public static final String CLEAN_ARTIFACTS_TASK_NAME = "cleanArtifacts";
    public static final String PUBLISH_ALL_TASK_NAME = "publishAll";

    @Override
    public void apply(Project project) {
        //确保插件只能应用于 root 项目，应用于子项目时在配置阶段直接报错终止。
        if (project != project.getRootProject()) {
            throw new GradleException("The spindle plugin can only be applied to the root project, but it was applied to subproject \"" + project.getPath() + "\". Apply the plugin in the build script of the root project.");
        }

        SpindleExtension extension = project.getExtensions().create(EXTENSION_NAME, SpindleExtension.class, project.getObjects());
        PublishExtension publish = extension.getPublish();

        ModrinthExtension modrinth = publish.getModrinth();
        project.getTasks().register(TASK_NAME, PublishToModrinthTask.class, task -> {
            task.setGroup("publishing");
            task.setDescription("Publishes the build artifacts under the configured path to Modrinth, one file at a time, via the Create Version API.");
            task.getModName().set(project.provider(publish::getModName));
            task.getToken().set(project.provider(modrinth::getToken));
            task.getProjectId().set(project.provider(modrinth::getProjectId));
            task.getLoaders().set(project.provider(modrinth::getLoaders));
            task.getEnvironment().set(project.provider(modrinth::getEnvironment));
            task.getVersionType().set(project.provider(modrinth::getVersionType));
            task.getStatus().set(project.provider(modrinth::getStatus));
            task.getRequestedStatus().set(project.provider(modrinth::getRequestedStatus));
            task.getDependencies().set(project.provider(modrinth::getDependencies));
            task.getFileDirectory().set(project.provider(extension::getFileDirectory));
            task.getMaxMinecraftVersion().set(project.provider(modrinth::getMaxMinecraftVersion));
            task.getProjectDirectory().set(project.getLayout().getProjectDirectory());
            task.getChangelog().set(project.provider(publish::getChangelog));
        });

        GithubExtension github = publish.getGithub();
        project.getTasks().register(GITHUB_TASK_NAME, PublishToGithubTask.class, task -> {
            task.setGroup("publishing");
            task.setDescription("Publishes the build artifacts under the configured path to a GitHub Release, one release with all assets, via the Releases API.");
            task.getModName().set(project.provider(publish::getModName));
            task.getToken().set(project.provider(github::getToken));
            task.getOwner().set(project.provider(github::getOwner));
            task.getRepo().set(project.provider(github::getRepo));
            task.getTagTemplate().set(project.provider(github::getTagTemplate));
            task.getLabel().set(project.provider(github::getLabel));
            task.getTargetCommitish().set(project.provider(github::getTargetCommitish));
            task.getFileDirectory().set(project.provider(extension::getFileDirectory));
            task.getProjectDirectory().set(project.getLayout().getProjectDirectory());
            task.getChangelog().set(project.provider(publish::getChangelog));
        });

        project.getTasks().register(COLLECT_LIBS_TASK_NAME, CollectLibsTask.class, task -> {
            task.setGroup("build");
            task.setDescription("Moves all files and directories under each subproject's build/libs recursively into the root project's configured file directory.");
            task.getFileDirectory().set(project.provider(extension::getFileDirectory));
        });

        project.getTasks().register(CLEAN_ARTIFACTS_TASK_NAME, CleanArtifactsTask.class, task -> {
            task.setGroup("build");
            task.setDescription("Deletes all subdirectories and non-conforming files under the root project's configured file directory, and among the remaining files keeps only those with the latest mod version.");
            task.getFileDirectory().set(project.provider(extension::getFileDirectory));
        });

        project.getTasks().register(PUBLISH_ALL_TASK_NAME, task -> {
            task.setGroup("publishing");
            task.setDescription("Runs the publish task of every project that has the maven-publish plugin applied; projects without it are silently skipped.");
            for (Project subproject : project.getAllprojects()) {
                if (subproject == project && !extension.isIncludeRootPublish()) {
                    continue;
                }
                if (!subproject.getPluginManager().hasPlugin("maven-publish")) {
                    continue;
                }
                task.dependsOn(subproject.getPath() + ":" + "publish");
            }
        });
    }
}
