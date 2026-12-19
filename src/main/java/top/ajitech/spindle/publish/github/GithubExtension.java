package top.ajitech.spindle.publish.github;

public class GithubExtension {
    private String token;
    private String owner;
    private String repo;

    /** tag 模板，{version} 占位符替换为文件名中的模组版本，默认 v{version}。 */
    private String tagTemplate = "v{version}";

    /** 发布形态标签，决定 prerelease 与 make_latest，默认 latest。 */
    private GithubLabel label = GithubLabel.LATEST;

    /** 打标指向的分支或提交；未配置时不随请求发送，由 GitHub 使用默认分支。 */
    private String targetCommitish;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getRepo() {
        return repo;
    }

    public void setRepo(String repo) {
        this.repo = repo;
    }

    public String getTagTemplate() {
        return tagTemplate;
    }

    public void setTagTemplate(String tagTemplate) {
        this.tagTemplate = tagTemplate;
    }

    public GithubLabel getLabel() {
        return label;
    }

    public void setLabel(GithubLabel label) {
        this.label = label;
    }

    public String getTargetCommitish() {
        return targetCommitish;
    }

    public void setTargetCommitish(String targetCommitish) {
        this.targetCommitish = targetCommitish;
    }
}
