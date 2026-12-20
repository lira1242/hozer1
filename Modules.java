package com.dexter.client.module;

import com.dexter.client.DexterClient;
import com.dexter.client.gui.ClickGuiScreen;
import com.dexter.client.hud.Notifications;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Modules {
    private static final List<Mod> MODS = new ArrayList<>();
    private static final Map<Integer, Boolean> PREV = new HashMap<>();

    private Modules() {}

    public static void init() {
        MODS.add(new KillAura());
        MODS.add(new AutoTotem());
        MODS.add(new Fly());
        MODS.add(new Sprint());
        MODS.add(new Fullbright());
        MODS.add(new EntityEsp());
        MODS.add(new ItemEsp());
        MODS.add(new AutoRespawn());
        Mod hud = new HudMod();
        MODS.add(hud);
        hud.setEnabled(true);
    }

    public static List<Mod> all() { return Collections.unmodifiableList(MODS); }

    public static List<Mod> of(Category c) {
        List<Mod> out = new ArrayList<>();
        for (Mod m : MODS) if (m.category() == c) out.add(m);
        return out;
    }

    public static Mod get(String name) {
        for (Mod m : MODS) if (m.name().equals(name)) return m;
        return null;
    }

    public static void toggle(Mod m) {
        m.toggle();
        Mod hud = get("HUD");
        if (hud != null && hud.isEnabled() && hud.on("Notifications")) {
            Notifications.push(m.name() + (m.isEnabled() ? " enabled" : " disabled"));
        }
    }

    /** Edge-detected key press, polled directly from GLFW. */
    public static boolean pressedEdge(long window, int key) {
        boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
        boolean was = PREV.getOrDefault(key, false);
        PREV.put(key, down);
        return down && !was;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long window = mc.getWindow().getHandle();

        boolean openGui = pressedEdge(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (openGui && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new ClickGuiScreen());
        }

        for (Mod m : MODS) {
            if (m.key() > 0) {
                boolean edge = pressedEdge(window, m.key());
                if (edge && mc.currentScreen == null) toggle(m);
            }
            if (m.isEnabled() && mc.player != null && mc.world != null) {
                try {
                    m.onTick();
                } catch (RuntimeException e) {
                    DexterClient.LOGGER.error("Module {} crashed and was disabled", m.name(), e);
                    m.setEnabled(false);
                }
            }
        }
    }

    // ------------------------------------------------------------------ modules

    public static final class KillAura extends Mod {
        public static LivingEntity target;
        private final Setting range = add(Setting.num("Range", 3.5, 2, 6));
        private final Setting players = add(Setting.bool("Players", true));
        private final Setting mobs = add(Setting.bool("Mobs", true));

        public KillAura() { super("KillAura", Category.COMBAT, GLFW.GLFW_KEY_R); }

        @Override protected void onDisable() { target = null; }

        @Override public void onTick() {
            var p = mc.player;
            var w = mc.world;
            target = null;
            if (p == null || w == null || mc.interactionManager == null || p.isDead()) return;
            if (mc.currentScreen != null) return;

            LivingEntity best = null;
            float bestDist = Float.MAX_VALUE;
            for (Entity e : w.getEntities()) {
                if (!(e instanceof LivingEntity living) || e == p || !living.isAlive()) continue;
                if (e instanceof ArmorStandEntity) continue;
                boolean isPlayer = e instanceof PlayerEntity;
                if (isPlayer ? !players.enabled() : !mobs.enabled()) continue;
                float dist = p.distanceTo(e);
                if (dist > range.number() || dist >= bestDist) continue;
                best = living;
                bestDist = dist;
            }
            target = best;
            if (best == null || p.getAttackCooldownProgress(0.5f) < 1.0f) return;

            mc.interactionManager.attackEntity(p, best);
            p.swingHand(Hand.MAIN_HAND);
        }
    }

    public static final class AutoTotem extends Mod {
        private final Setting delay = add(Setting.num("Delay (ticks)", 2, 0, 20));
        private int cooldown;

        public AutoTotem() { super("Auto Totem", Category.COMBAT, GLFW.GLFW_KEY_Y); }

        @Override protected void onEnable() { cooldown = 0; }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;
            if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
                cooldown = 0;
                return;
            }
            if (cooldown++ < delay.integer()) return;

            int slot = -1;
            for (int i = 0; i < 36; i++) {
                if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) return;
            int handlerSlot = slot < 9 ? slot + 36 : slot;
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, handlerSlot, 40, SlotActionType.SWAP, p);
            cooldown = 0;
        }
    }

    public static final class Fly extends Mod {
        private final Setting speed = add(Setting.num("Speed", 2.0, 0.5, 10));

        public Fly() { super("Fly", Category.MOVEMENT, GLFW.GLFW_KEY_G); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null) return;
            var abilities = p.getAbilities();
            abilities.allowFlying = true;
            abilities.setFlySpeed((float) (speed.number() * 0.05));
            if (!p.isOnGround()) abilities.flying = true;
        }

        @Override protected void onDisable() {
            var p = mc.player;
            if (p == null) return;
            var abilities = p.getAbilities();
            abilities.setFlySpeed(0.05f);
            if (!p.isCreative() && !p.isSpectator()) {
                abilities.allowFlying = false;
                abilities.flying = false;
            }
        }
    }

    public static final class Sprint extends Mod {
        public Sprint() { super("Auto Sprint", Category.MOVEMENT, GLFW.GLFW_KEY_H); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null) return;
            if (mc.options.forwardKey.isPressed() && !p.isSneaking() && !p.horizontalCollision
                    && p.getHungerManager().getFoodLevel() > 6) {
                p.setSprinting(true);
            }
        }
    }

    public static final class Fullbright extends Mod {
        public Fullbright() { super("Fullbright", Category.VISUALS, GLFW.GLFW_KEY_B); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null) return;
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 300) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0, false, false, false));
            }
        }

        @Override protected void onDisable() {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    public static final class EntityEsp extends Mod {
        private final Setting players = add(Setting.bool("Players", true));
        private final Setting mobs = add(Setting.bool("Mobs", true));

        public EntityEsp() { super("Entity ESP", Category.VISUALS, GLFW.GLFW_KEY_U); }

        @Override public void onTick() {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities()) {
                if (!(e instanceof LivingEntity) || e == mc.player || e instanceof ArmorStandEntity) continue;
                e.setGlowing(e instanceof PlayerEntity ? players.enabled() : mobs.enabled());
            }
        }

        @Override protected void onDisable() {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof LivingEntity && e != mc.player) e.setGlowing(false);
            }
        }
    }

    public static final class ItemEsp extends Mod {
        public ItemEsp() { super("Item ESP", Category.VISUALS, GLFW.GLFW_KEY_I); }

        @Override public void onTick() {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities()) if (e instanceof ItemEntity) e.setGlowing(true);
        }

        @Override protected void onDisable() {
            if (mc.world == null) return;
            for (Entity e : mc.world.getEntities()) if (e instanceof ItemEntity) e.setGlowing(false);
        }
    }

    public static final class AutoRespawn extends Mod {
        public AutoRespawn() { super("Auto Respawn", Category.PLAYER, GLFW.GLFW_KEY_K); }

        @Override public void onTick() {
            var p = mc.player;
            if (p != null && p.isDead()) p.requestRespawn();
        }
    }

    /** Holds the toggles of every HUD widget. */
    public static final class HudMod extends Mod {
        public HudMod() {
            super("HUD", Category.OTHER, 0);
            add(Setting.bool("Watermark", true));
            add(Setting.bool("Cooldowns", true));
            add(Setting.bool("Hot Keys", true));
            add(Setting.bool("Inventory", true));
            add(Setting.bool("Target HUD", true));
            add(Setting.bool("Coordinates", true));
            add(Setting.bool("Module List", true));
            add(Setting.bool("Notifications", true));
        }
    }
}
