package infinityitemeditor.creative;

/** Which creative inventory opens, chosen in the settings. */
public enum CreativeLook {
    /** The compact window, drawn with the game's own textures (resource packs apply). */
    MINECRAFT,
    /** The compact window in the editor's style. */
    EDITOR,
    /** The game's own screen, untouched. */
    ORIGINAL;

    public boolean compact() {
        return this != ORIGINAL;
    }

    public String translationKey() {
        return "gui.creative.look." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
