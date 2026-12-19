package top.ajitech.spindle;

import javax.inject.Inject;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.Action;

/**
 * 插件根扩展，通过 {@code spindle { publish { ... } } } 配置。
 */
public class SpindleExtension {
    private String fileDirectory = "build/libs";

    private final PublishExtension publish;

    @Inject
    public SpindleExtension(ObjectFactory objects) {
        this.publish = objects.newInstance(PublishExtension.class);
    }

    public String getFileDirectory() {
        return fileDirectory;
    }

    public void setFileDirectory(String fileDirectory) {
        this.fileDirectory = fileDirectory;
    }

    public PublishExtension getPublish() {
        return publish;
    }

    public void publish(Action<? super PublishExtension> action) {
        action.execute(publish);
    }
}
