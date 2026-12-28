package infinityitemeditor.tabs;

import infinityitemeditor.core.TextFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.SignText;

import java.util.ArrayList;
import java.util.List;

/**
 * Written signs against e-dating and giving away personal details, one by one or as a whole wall.
 *
 * <p>They are waxed: nobody can rewrite them, and the game doesn't open the editor when one is placed. A line has to fit
 * in 90 pixels, or the game cuts it off.
 */
public final class SafetySigns {
    /** In the custom_data of an item that builds a wall: the id of the group. */
    private static final String WALL_KEY = "iie_sign_wall";

    /**
     * @param glow the dye the text glows in, which gives it an outline in a dark shade
     */
    record Sign(String title, DyeColor glow, List<String> lines) implements TfToolkit.Entry {
        @Override
        public String name() {
            return title;
        }

        @Override
        public ItemStack stack(int color) {
            ItemStack stack = new ItemStack(Items.DARK_OAK_SIGN);
            TabContents.name(stack, String.format("&#%06X&l%s", color, title));
            List<Component> messages = new ArrayList<>();
            for (String line : lines) messages.add(TextFormat.parse(line));
            SignText text = new SignText(List.copyOf(messages), List.copyOf(messages), glow, true);
            stack.set(DataComponents.SIGN_TEXT_FRONT, text);
            stack.set(DataComponents.SIGN_TEXT_BACK, text);
            stack.set(DataComponents.WAXED, Unit.INSTANCE);
            return stack;
        }
    }

    /** The item that builds all signs of a group at once. */
    record Wall(String id, String name, int signs) implements TfToolkit.Entry {
        @Override
        public ItemStack stack(int color) {
            ItemStack stack = new ItemStack(Items.DARK_OAK_HANGING_SIGN);
            TabContents.name(stack, String.format("&#%06X&l%s", color, name));
            CompoundTag data = new CompoundTag();
            data.putString(WALL_KEY, id);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    lore("Builds all " + signs + " signs of this section at once", ChatFormatting.GRAY),
                    lore("Right-click the ground: a new wall, facing you", ChatFormatting.DARK_GRAY),
                    lore("Right-click a wall: the signs go on that wall", ChatFormatting.DARK_GRAY),
                    lore("Breaks what's in the way, but never chests and the like", ChatFormatting.DARK_GRAY))));
            return stack;
        }
    }

    /** Signs that belong together, in reading order, five to a row on a wall. */
    record Group(String id, String title, int color, String box, String wallName, List<Sign> signs) {
        TfToolkit.Section section() {
            List<TfToolkit.Entry> entries = new ArrayList<>();
            entries.add(new Wall(id, wallName, signs.size()));
            entries.addAll(signs);
            return new TfToolkit.Section(title, color, box, List.copyOf(entries));
        }
    }

    private static final String RED = "&#FF3B30", PALE = "&#FFD9D6", ORANGE = "&#FF9F0A", CREAM = "&#FFEBC8", YELLOW = "&#FFE620", ICE = "&#D6F0FF",
            VIOLET = "&#C77DFF", LILAC = "&#F0E0FF";

    private static final Group WARNINGS = new Group("warnings", "E-dating warning signs", 0xFF3B30, "red", "Warning Wall", List.of(
            red("NO E-DATING", "This is a game,", "not a dating app.", RED + "&lSTOP."),
            red("NOBODY HERE", RED + "&lIS YOUR DATE", "You have no idea", "who they are."),
            red("THINK FIRST", "That \"cute\" name", "could be a child.", RED + "&lWalk away."),
            red("HOW OLD R U?", "Why do you need", "to know that?", RED + "&lStop asking."),
            red("SEND A PIC?", "No. Asking for", "photos gets you", RED + "&lreported."),
            red("THEY'RE A KID?", "Then walk away.", "No excuses.", RED + "&lNone."),
            red("GROOMING", "is a real crime.", "Real police.", RED + "&lReal prison."),
            red("NO GF / BF ADS", "Predators look", "for them, and", RED + "&lthey answer."),
            red("\"JUST ONLINE\"", "The harm is real.", "Some kids carry", RED + "&lit for life."),
            red("LAST WARNING", "Keep flirting", "here and you", RED + "&llose access.")));

    private static final Group TRUTH = new Group("truth", "E-dating truth signs", 0xFF9F0A, "orange", "Truth Wall", List.of(
            orange("THE TRUTH", ORANGE + "&lOF E-DATING", "Kids get hurt", RED + "&levery day."),
            orange("WHO IS IT?", "Could be 14.", "Could be 45.", RED + "&lYou can't tell."),
            orange("A SKIN", ORANGE + "&lIS NOT A FACE", "Anyone can wear", "any skin."),
            orange("\"I'M 13 TOO\"", "Anyone can type", "that. Adults", RED + "&ldo type that."),
            orange("SO NICE...", "First kind words,", "then secrets.", RED + "&lIt's grooming."),
            orange("\"DON'T TELL\"", "Secrets keep you", "alone with them.", RED + "&lSo tell."),
            orange("\"ADD ME\"", "They want you", "alone, far from", RED + "&lany help."),
            orange("ONE PIC", "Strangers can", "pass it around", RED + "&lfor years."),
            orange("THEN: THREATS", "\"Send more, or", "everyone sees", "this one.\""),
            orange("FREE GIFTS", "aren't free.", "They will want", "something back."),
            orange("\"IF YOU LOVED", ORANGE + "&lME, YOU WOULD\"", "That isn't love.", RED + "&lIt's a trap."),
            orange("HIDING IT?", "If your parents", "can't know, it", "isn't safe."),
            orange("NEVER MEET UP", "Some kids went.", "Some of them", RED + "never came back."),
            orange("NO SHAME", "It's not your", "fault, even if", "you replied."),
            orange("GET OUT NOW", "Stop replying.", "Keep the proof.", "Tell an adult.")));

    /**
     * Two things that really happened on the server, a row each: someone who went after a 12-year-old's accounts, and
     * someone who asked a kid for their address. No names, accounts or places.
     */
    private static final Group REAL = new Group("real", "Real case signs", 0xC77DFF, "purple", "Real Case Wall", List.of(
            purple("REAL CASE", "This happened", "on this server.", RED + "&lTo a kid."),
            purple("\"BE FRIENDS?\"", "Not one minute", "later: \"do u use", "Instagram?\""),
            purple("\"SHARE IT, IF", VIOLET + "&lUR COMFY\"", "Sounds kind.", RED + "&lIt's pressure."),
            purple("\"I AM 12\"", "The kid said so.", "The creep", RED + "&lkept going."),
            purple("10 MINUTES", "From \"hi\" to a", "creep's Insta in", RED + "&la kid's hands."),
            purple("\"WHERE DO", VIOLET + "&lU LIVE?\"", "Another creep,", RED + "&lanother kid."),
            purple("THE TRICK", "The creep gave", "an address first,", RED + "&lto get yours."),
            purple("THE KID SAID", "\"My mom says I", "can't tell you", "that.\""),
            purple("BE THAT KID", "Say no. Stop", "talking. Tell", "your parents."),
            purple("BOTH BANNED", "Two creeps gone.", "There are more.", RED + "&lStay careful.")));

    private static final Group PRIVATE =new Group("private", "Private info signs", 0x40C4FF, "light_blue", "Private Info Wall", List.of(
            blue("NEVER SHARE", YELLOW + "&lTHESE ONLINE", "Not with friends", "from a server."),
            blue("REAL NAME", "One search can", "lead to family,", RED + "&lthen to you."),
            blue("YOUR AGE", "It tells creeps", "who to go for.", RED + "&lDon't say it."),
            blue("YOUR ADDRESS", "Say it once and", "a stranger knows", RED + "&lyour door."),
            blue("YOUR SCHOOL", "Now they know", "where you are", RED + "&levery day."),
            blue("YOUR CITY", "City + name +", "school = you.", RED + "&lFound."),
            blue("HOME ALONE?", "Never say so.", "Someone may be", RED + "&lwaiting for it."),
            blue("PHOTOS", "Your face, room", "or window can", "give you away."),
            blue("SCREENSHOTS", "Check for names,", "emails and tabs", "before you send."),
            blue("PHONE NUMBER", "They can call,", "scam and scare", "you any time."),
            blue("DISCORD, SNAP", "One add, and they", "see your friends", "and your life."),
            blue("PASSWORDS", "No real admin", "will ever ask", "you for one."),
            blue("STRANGE LINKS", "One click can", "cost you your", "whole account."),
            blue("YOUR BIRTHDAY", "With your name,", "it helps them", "pose as you."),
            blue("ALREADY TOLD?", "Tell a parent and", "an admin today.", "It's not too late.")));

    static final List<Group> GROUPS = List.of(WARNINGS, TRUTH, REAL, PRIVATE);

    private SafetySigns() {
    }

    private static Sign red(String title, String... rest) {
        return sign(title, DyeColor.RED, RED, PALE, rest);
    }

    private static Sign orange(String title, String... rest) {
        return sign(title, DyeColor.ORANGE, ORANGE, CREAM, rest);
    }

    private static Sign purple(String title, String... rest) {
        return sign(title, DyeColor.PURPLE, VIOLET, LILAC, rest);
    }

    private static Sign blue(String title, String... rest) {
        return sign(title, DyeColor.BLUE, YELLOW, ICE, rest);
    }

    /** The title in bold, then three lines, which can bring their own color. */
    private static Sign sign(String title, DyeColor glow, String loud, String calm, String... rest) {
        List<String> lines = new ArrayList<>();
        lines.add(loud + "&l" + title);
        for (String line : rest) lines.add(line.startsWith("&") ? line : calm + line);
        return new Sign(title, glow, List.copyOf(lines));
    }

    private static Component lore(String text, ChatFormatting color) {
        return Component.literal(text).withStyle(style -> style.withItalic(false).withColor(color));
    }

    /** The signs this item puts up, in reading order. Empty if it isn't one that builds a wall. */
    public static List<ItemStack> wall(ItemStack held) {
        CustomData data = held.get(DataComponents.CUSTOM_DATA);
        if (data == null) return List.of();
        String id = data.copyTag().getStringOr(WALL_KEY, "");
        for (Group group : GROUPS) {
            if (group.id().equals(id)) return group.signs().stream().map(sign -> sign.stack(group.color())).toList();
        }
        return List.of();
    }
}
