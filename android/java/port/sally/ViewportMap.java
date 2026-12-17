package port.sally;

public final class ViewportMap {
    private ViewportMap() {}
    public static int map(float pos, int screen, int game) {
        if (screen <= 0 || game <= 0) throw new IllegalArgumentException("Invalid viewport");
        return Math.max(0, Math.min(game - 1, (int)((double)pos * game / screen)));
    }
}
