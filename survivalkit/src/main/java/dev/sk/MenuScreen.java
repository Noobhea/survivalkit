package dev.sk;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Component.literal("SurvivalKit")); }

    @Override
    protected void init() {
        Config c = SurvivalKit.config;
        int x = width / 2 - 155, y = 20;
        toggle(x, y, "飛行", () -> c.flight, () -> c.flight = !c.flight);
        toggle(x + 105, y, "NoClip", () -> c.noclip, () -> c.noclip = !c.noclip);
        toggle(x + 210, y, "夜視", () -> c.nightVision, () -> c.nightVision = !c.nightVision);
        slider(x, y += 26, "飛行/Freecam 速度", 0.1, 20, c.fly, v -> c.fly = v);
        slider(x, y += 24, "移動速度", 0.1, 10, c.move, v -> c.move = v);
        slider(x, y += 24, "游泳速度", 0.1, 10, c.swim, v -> c.swim = v);
        slider(x, y += 24, "跳躍力道", 0.5, 5, c.jump, v -> c.jump = v);
        slider(x, y += 24, "挖掘速度", 0.1, 50, c.mine, v -> c.mine = v);
        slider(x, y += 24, "飢餓消耗 (0=不餓)", 0, 5, c.hunger, v -> c.hunger = v);
        addRenderableWidget(Button.builder(Component.literal("全部重設"), b -> {
            c.fly = c.move = c.swim = c.jump = c.mine = c.hunger = 1;
            c.flight = c.noclip = c.nightVision = false;
            rebuildWidgets();
        }).bounds(x, y + 28, 310, 20).build());
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Runnable flip) {
        addRenderableWidget(Button.builder(label(name, get), b -> {
            flip.run();
            b.setMessage(label(name, get));
        }).bounds(x, y, 100, 20).build());
    }

    private static Component label(String name, BooleanSupplier get) {
        return Component.literal(name + ": " + (get.getAsBoolean() ? "開" : "關"));
    }

    private void slider(int x, int y, String name, double min, double max, double now, DoubleConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x, y, 310, 20, Component.empty(), (now - min) / (max - min)) {
            { updateMessage(); }
            private double real() { return Math.round((min + value * (max - min)) * 10) / 10.0; }
            @Override protected void updateMessage() { setMessage(Component.literal(name + ": " + real() + "x")); }
            @Override protected void applyValue() { set.accept(real()); }
        });
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() { SurvivalKit.config.save(); }
}
