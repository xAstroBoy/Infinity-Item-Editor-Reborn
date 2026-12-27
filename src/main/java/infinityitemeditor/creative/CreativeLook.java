package infinityitemeditor.creative;

/** Which creative inventory opens, chosen in the settings. */
public enum CreativeLook {
    /** The compact window, drawn with the game's own textures (resource packs apply). */
    MINECRAFT,
    /** The compact window in the editor's style. */
    EDITOR,
    /** The game's own screen with the editor's row of buttons and the delete slot added. */
    ORIGINAL_BUTTONS,
    /** The game's own screen, untouched. */
    ORIGINAL;

    public boolean compact() {
        return this == MINECRAFT || this == EDITOR;
    }

    public String translationKey() {
        return "gui.creative.look." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
