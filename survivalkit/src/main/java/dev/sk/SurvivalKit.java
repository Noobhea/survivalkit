package dev.sk;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import java.util.UUID;

public class SurvivalKit implements ClientModInitializer {
    public static Config config;
    /** Set only while playing your own singleplayer world. */
    public static volatile UUID host;
    public static Marker camera;
    private static boolean grantedFlight;

    private static KeyMapping menuKey, flightKey, noclipKey, freecamKey, visionKey;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("survivalkit", "main"));
        menuKey = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        flightKey = key("flight", GLFW.GLFW_KEY_G, cat);
        noclipKey = key("noclip", GLFW.GLFW_KEY_N, cat);
        freecamKey = key("freecam", GLFW.GLFW_KEY_V, cat);
        visionKey = key("vision", GLFW.GLFW_KEY_B, cat);
        ClientTickEvents.END_CLIENT_TICK.register(SurvivalKit::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            UUID id = host;
            if (id == null) return;
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) serverTick(p);
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.survivalkit." + name, InputConstants.Type.KEYSYM, code, cat));
    }

    private static void say(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }

    private static void clientTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || !mc.hasSingleplayerServer()) {
            host = null;
            camera = null;
            config.noclip = false;
            if (p != null) while (menuKey.consumeClick()) say(mc, "只能在單人世界使用");
            return;
        }
        host = p.getUUID();

        while (menuKey.consumeClick()) mc.setScreen(new MenuScreen());
        while (flightKey.consumeClick()) { config.flight = !config.flight; say(mc, "飛行: " + config.flight); config.save(); }
        while (noclipKey.consumeClick()) { config.noclip = !config.noclip; say(mc, "NoClip: " + config.noclip); }
        while (visionKey.consumeClick()) { config.nightVision = !config.nightVision; say(mc, "夜視: " + config.nightVision); config.save(); }
        while (freecamKey.consumeClick()) toggleFreecam(mc);

        if (camera != null && (camera.level() != mc.level || !p.isAlive())) toggleFreecam(mc);

        p.getAbilities().setFlyingSpeed((float) (0.05 * config.fly));
        if (config.noclip) p.getAbilities().flying = true;

        if (camera != null) {
            moveCamera(mc);
        } else if (p.isInWater() && !p.getAbilities().flying && config.swim != 1) {
            // extra (or reduced) displacement on top of vanilla, so it never compounds
            p.move(MoverType.SELF, p.getDeltaMovement().scale(config.swim - 1));
        }
    }

    private static void toggleFreecam(Minecraft mc) {
        if (camera != null) {
            camera = null;
            mc.setCameraEntity(mc.player);
            say(mc, "Freecam: false");
            return;
        }
        LocalPlayer p = mc.player;
        Marker m = new Marker(EntityType.MARKER, mc.level);
        Vec3 eye = p.getEyePosition();
        m.setPos(eye.x, eye.y, eye.z);
        m.setYRot(p.getYRot());
        m.setXRot(p.getXRot());
        m.setOldPosAndRot();
        camera = m;
        mc.setCameraEntity(m);
        say(mc, "Freecam: true");
    }

    private static void moveCamera(Minecraft mc) {
        camera.setOldPosAndRot();
        if (mc.screen != null) return;
        double f = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
        double s = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
        double y = (mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0);
        double yaw = Math.toRadians(camera.getYRot());
        double speed = 0.5 * config.fly * (mc.options.keySprint.isDown() ? 2 : 1);
        camera.setPos(
                camera.getX() + (-Math.sin(yaw) * f + Math.cos(yaw) * s) * speed,
                camera.getY() + y * speed,
                camera.getZ() + (Math.cos(yaw) * f + Math.sin(yaw) * s) * speed);
    }

    private static void serverTick(ServerPlayer p) {
        Config c = config;
        var a = p.getAbilities();
        boolean survival = !p.isCreative() && !p.isSpectator();
        boolean wantFlight = c.flight || c.noclip;
        boolean changed = false;
        if (wantFlight && survival) {
            if (!a.mayfly) { a.mayfly = true; changed = true; }
            if (c.noclip && !a.flying) { a.flying = true; changed = true; }
            grantedFlight = true;
        } else if (grantedFlight) {
            if (survival) { a.mayfly = false; a.flying = false; changed = true; }
            grantedFlight = false;
        }
        float fs = (float) (0.05 * c.fly);
        if (Math.abs(a.getFlyingSpeed() - fs) > 1e-5f) { a.setFlyingSpeed(fs); changed = true; }
        if (changed) p.onUpdateAbilities();
        if (a.flying) p.resetFallDistance();

        multiply(p, Attributes.MOVEMENT_SPEED, "move", c.move);
        multiply(p, Attributes.JUMP_STRENGTH, "jump", c.jump);
        multiply(p, Attributes.BLOCK_BREAK_SPEED, "mine", c.mine);
        modify(p, Attributes.SAFE_FALL_DISTANCE, "fall",
                c.jump > 1 ? 3 * (c.jump * c.jump - 1) : 0, AttributeModifier.Operation.ADD_VALUE);

        MobEffectInstance nv = p.getEffect(MobEffects.NIGHT_VISION);
        if (c.nightVision) {
            if (nv == null) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
        } else if (nv != null && nv.isInfiniteDuration()) {
            p.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private static void multiply(ServerPlayer p, Holder<Attribute> attr, String name, double factor) {
        modify(p, attr, name, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void modify(ServerPlayer p, Holder<Attribute> attr, String name, double amount,
                               AttributeModifier.Operation op) {
        AttributeInstance i = p.getAttribute(attr);
        if (i == null) return;
        Identifier id = Identifier.fromNamespaceAndPath("survivalkit", name);
        if (Math.abs(amount) < 1e-6) { i.removeModifier(id); return; }
        AttributeModifier old = i.getModifier(id);
        if (old == null || old.amount() != amount) i.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
    }
}
