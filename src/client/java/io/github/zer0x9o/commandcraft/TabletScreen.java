package io.github.zer0x9o.commandcraft;

import io.github.zer0x9o.commandcraft.simulation.ProductionQueue;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A disposable production exercise. Neither preview edits the world. */
final class TabletScreen extends Screen {
    // Each screen owns its drill. The commander screen holds this instance until Escape.
    private final ProductionQueue queue = new ProductionQueue();
    private long credits = 500;
    private String mode = "Choose a battlefield preview";

    /** Reset the exercise only on opening, never during window resize. */
    TabletScreen() {
        super(Component.literal("CommandCraft"));
        queue.add(1000, 10);
    }

    /** Rebuild controls around the center so GUI scale changes preserve progress. */
    @Override
    protected void init() {
        int x = width / 2, y = height / 2;
        button(
                "Camera preview",
                x - 124,
                y - 58,
                b -> {
                    // A published LAN session cannot provide the paused, private camera exercise.
                    if (minecraft.hasSingleplayerServer()
                            && !minecraft.getSingleplayerServer().isPublished()
                            && minecraft.player != null
                            && minecraft.player.isCreative()) {
                        minecraft.gui.setScreen(new CommanderScreen(this));
                    } else mode = "Use a private Creative world";
                });
        button("Dedicated RTS", x + 4, y - 58, b -> mode = "Dedicated / mirrored starts planned");
        button("Advance 1 step", x - 124, y + 23, b -> credits = queue.step(credits));
        button("Deposit $500", x + 4, y + 23, b -> credits += 500);
        button("Queue tank", x - 124, y + 48, b -> queue.add(1000, 10));
        button("Close", x + 4, y + 48, b -> onClose());
    }

    /** Register one control accessible by keyboard at its scaled GUI coordinates. */
    private void button(String label, int x, int y, Button.OnPress action) {
        addRenderableWidget(
                Button.builder(Component.literal(label), action).bounds(x, y, 120, 20).build());
    }

    /** Draw drill status alongside vanilla controls. Rendering never advances simulation. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int x = width / 2, y = height / 2;
        g.centeredText(font, "COMMANDCRAFT   /   ECONOMY DRILL", x, y - 77, 0xff80ffe0);
        g.centeredText(font, mode, x, y - 32, 0xffdddddd);
        // Every order on this screen costs 1,000 credits over ten equal steps.
        String state = queue.pending() == 0 ? "Idle" : credits < 100 ? "Paused" : "Ready";
        g.centeredText(
                font,
                "$" + credits + "   /   " + state + "   /   Tank $1000",
                x,
                y - 16,
                0xffffffff);
        g.centeredText(
                font,
                "Steps "
                        + queue.elapsed()
                        + "/10    Queued "
                        + queue.pending()
                        + "    Built "
                        + queue.completed(),
                x,
                y,
                0xffffd479);
    }
}
