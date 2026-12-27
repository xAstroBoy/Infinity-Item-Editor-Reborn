package infinityitemeditor.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Colors at positions from 0 to 1, blended in between. */
public record Gradient(List<Stop> stops) {
    public static final int MAX_STOPS = 10;

    public record Stop(double pos, int rgb) {
    }

    public Gradient {
        stops = stops.stream().sorted(Comparator.comparingDouble(Stop::pos)).toList();
        if (stops.isEmpty()) throw new IllegalArgumentException("A gradient needs a color");
    }

    /** Colors at equal distances. */
    public static Gradient even(List<Integer> colors) {
        List<Stop> stops = new ArrayList<>();
        for (int i = 0; i < colors.size(); i++) stops.add(new Stop(colors.size() == 1 ? 0 : i / (double) (colors.size() - 1), colors.get(i)));
        return new Gradient(stops);
    }

    /**
     * Colors that look equally bright and equally far apart, so short text blends too. The server's own
     * {@code <rainbow>} goes from bright yellow to dark blue in a few letters.
     */
    private static final Gradient RAINBOW = even(List.of(0xFF7172, 0xCB9E07, 0x0AC46E, 0x09B7DC, 0x9E94FF, 0xF66EB0));

    public static Gradient rainbow() {
        return RAINBOW;
    }

    public int at(double t) {
        Stop last = stops.getFirst();
        for (Stop stop : stops) {
            if (t <= stop.pos()) {
                double width = stop.pos() - last.pos();
                return width <= 0 ? stop.rgb() : mix(last.rgb(), stop.rgb(), (t - last.pos()) / width);
            }
            last = stop;
        }
        return last.rgb();
    }

    private static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int from = a >> shift & 0xFF, to = b >> shift & 0xFF;
            out |= (int) Math.round(from + (to - from) * t) << shift;
        }
        return out;
    }

    /**
     * The same gradient with colors at equal distances, which is all {@code <gradient>} can do. Null if that
     * would take too many colors.
     */
    public List<Integer> evenColors() {
        for (int n = Math.max(2, stops.size()); n <= 13; n++) {
            boolean fits = true;
            for (Stop stop : stops) {
                double slot = stop.pos() * (n - 1);
                if (Math.abs(slot - Math.round(slot)) / (n - 1) > 0.02) fits = false;
            }
            if (!fits) continue;
            List<Integer> colors = new ArrayList<>();
            for (int i = 0; i < n; i++) colors.add(at(i / (double) (n - 1)));
            return colors;
        }
        return null;
    }
}
