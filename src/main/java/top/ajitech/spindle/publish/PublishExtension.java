package top.ajitech.spindle.publish;

import javax.inject.Inject;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.Action;
import top.ajitech.spindle.publish.modrinth.ModrinthExtension;

public class PublishExtension {
    private String modName;

    private final ModrinthExtension modrinth;

    @Inject
    public PublishExtension(ObjectFactory objects) {
        this.modrinth = objects.newInstance(ModrinthExtension.class);
    }

    public String getModName() {
        return modName;
    }

    public void setModName(String modName) {
        this.modName = modName;
    }

    public ModrinthExtension getModrinth() {
        return modrinth;
    }

    public void modrinth(Action<? super ModrinthExtension> action) {
        action.execute(modrinth);
    }
}
