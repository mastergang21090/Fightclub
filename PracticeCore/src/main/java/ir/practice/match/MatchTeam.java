package ir.practice.match;

public enum MatchTeam {
    RED,
    BLUE;

    public MatchTeam opposite() {
        return this == RED ? BLUE : RED;
    }

    public String coloredName() {
        return this == RED ? "<red>Red</red>" : "<blue>Blue</blue>";
    }
}
