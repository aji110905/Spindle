package top.ajitech.spindle.publish.github;

public enum GithubLabel {
    NONE(false, "false"),
    PRE(true, "false"),
    LATEST(false, "true");

    private final boolean prerelease;
    private final String makeLatest;

    GithubLabel(boolean prerelease, String makeLatest) {
        this.prerelease = prerelease;
        this.makeLatest = makeLatest;
    }

    public boolean isPrerelease() {
        return prerelease;
    }

    public String getMakeLatest() {
        return makeLatest;
    }
}
