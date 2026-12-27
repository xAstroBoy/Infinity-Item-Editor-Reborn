package infinityitemeditor.tooltip;

import infinityitemeditor.config.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.ArrayList;
import java.util.List;

/** Shortens long item tooltips without losing anything they say. */
public final class TooltipLines {
    private TooltipLines() {
    }

    public static List<Component> shorten(List<Component> lines) {
        Minecraft mc = Minecraft.getInstance();
        // Tooltips are also made off the main thread, for the creative search.
        if (mc == null || !Config.get().fitTooltips || !mc.isSameThread() || lines.size() < 6) return lines;
        List<Component> out = new ArrayList<>(lines);
        mergeSignSides(out);
        // Enchantment descriptions (from mods) go first when they make the tooltip tall; Shift shows them.
        if (out.size() * 10 > mc.getWindow().getGuiScaledHeight() * 2 / 3 && !mc.hasShiftDown()
                && out.removeIf(line -> has(line, "enchantment.", ".desc"))) {
            out.add(Component.translatable("gui.tooltip.shift").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        return out;
    }

    /** A sign with the same text on both sides lists it once. */
    private static void mergeSignSides(List<Component> lines) {
        int front = find(lines, "sign.front_text"), back = find(lines, "sign.back_text");
        int count = back - front - 1;
        if (front < 0 || count < 1 || back + 1 + count > lines.size()) return;
        if (!lines.subList(front + 1, back).equals(lines.subList(back + 1, back + 1 + count))) return;
        lines.subList(back, back + 1 + count).clear();
        lines.set(front, Component.translatable("gui.tooltip.signsides").withStyle(ChatFormatting.GRAY));
    }

    private static int find(List<Component> lines, String key) {
        for (int i = 0; i < lines.size(); i++) if (has(lines.get(i), key, "")) return i;
        return -1;
    }

    private static boolean has(Component line, String start, String end) {
        if (line.getContents() instanceof TranslatableContents text && text.getKey().startsWith(start) && text.getKey().endsWith(end)) return true;
        for (Component part : line.getSiblings()) if (has(part, start, end)) return true;
        return false;
    }
}
