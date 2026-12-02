package ir.practice.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

public final class Text {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private Text() {}

    public static Component parse(String input) {
        if (input == null) return Component.empty();
        return MM.deserialize(input).decoration(TextDecoration.ITALIC, false);
    }

    public static void actionBar(Player player, String message) {
        player.sendActionBar(parse(message));
    }

    public static void title(Player player, String title, String subtitle, long fadeInMs, long stayMs, long fadeOutMs) {
        Title.Times times = Title.Times.times(
                Duration.ofMillis(fadeInMs),
                Duration.ofMillis(stayMs),
                Duration.ofMillis(fadeOutMs)
        );
        player.showTitle(Title.title(parse(title), parse(subtitle), times));
    }

    public static void msg(Player player, String message) {
        player.sendMessage(parse("<dark_gray>[<gold>Practice</gold>]</dark_gray> " + message));
    }
}
