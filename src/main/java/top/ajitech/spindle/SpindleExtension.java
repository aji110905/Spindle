package top.ajitech.spindle;

import javax.inject.Inject;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.Action;
import top.ajitech.spindle.publish.PublishExtension;

public class SpindleExtension {
    private String fileDirectory = "build/libs";
    private boolean includeRootPublish = true;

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

    public boolean isIncludeRootPublish() {
        return includeRootPublish;
    }

    public void setIncludeRootPublish(boolean includeRootPublish) {
        this.includeRootPublish = includeRootPublish;
    }

    public PublishExtension getPublish() {
        return publish;
    }

    public void publish(Action<? super PublishExtension> action) {
        action.execute(publish);
    }
}
