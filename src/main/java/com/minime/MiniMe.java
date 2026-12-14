package com.minime;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.UUID;

public class MiniMe implements ClientModInitializer {
    private static final double SIZE = 0.5;      // حجم الشخصية
    private static final double DISTANCE = 1.5;  // كم تبعد عنك
    private static final int ENTITY_ID = -973451;

    private MiniPlayer mini;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            mini = null;
            return;
        }
        if (mc.isPaused()) return;

        if (!player.isAlive() || player.isSpectator()) {
            if (mini != null) level.removeEntity(ENTITY_ID, Entity.RemovalReason.DISCARDED);
            mini = null;
            return;
        }

        if (mini == null || mini.isRemoved() || mini.level() != level) {
            mini = new MiniPlayer(level, player.getGameProfile().name());
            mini.setId(ENTITY_ID);
            mini.getAttribute(Attributes.SCALE).setBaseValue(SIZE);
            mini.setPos(player.getX(), player.getY(), player.getZ());
            mini.setOldPosAndRot();
            level.addEntity(mini);
            return;
        }

        double x = mini.getX(), y = mini.getY(), z = mini.getZ();
        double dx = player.getX() - x;
        double dz = player.getZ() - z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double moved = 0;

        if (dist > 16) {
            x = player.getX();
            y = player.getY();
            z = player.getZ();
        } else {
            if (dist > DISTANCE) {
                moved = Math.min((dist - DISTANCE) * 0.25, 0.8);
                x += dx / dist * moved;
                z += dz / dist * moved;
            }
            y += (player.getY() - y) * 0.35;
        }
        mini.moved = (float) moved;
        mini.setPos(x, y, z);

        if (dist > 0.3) {
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            mini.setYRot(yaw);
            mini.setYHeadRot(yaw);
            mini.setYBodyRot(yaw);
        }
    }

    private static class MiniPlayer extends RemotePlayer {
        float moved;

        MiniPlayer(ClientLevel level, String name) {
            super(level, new GameProfile(UUID.randomUUID(), name));
        }

        @Override
        public PlayerSkin getSkin() {
            LocalPlayer me = Minecraft.getInstance().player;
            return me != null ? me.getSkin() : super.getSkin();
        }

        public boolean isModelPartShown(PlayerModelPart part) {
            LocalPlayer me = Minecraft.getInstance().player;
            return me != null && me.isModelPartShown(part);
        }

        @Override
        public void calculateEntityAnimation(boolean useY) {
            walkAnimation.update(Math.min(moved * 6.0F, 1.0F), 0.4F, 1.0F);
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }

        @Override
        public boolean isPickable() {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void pushEntities() {
        }
    }
}
