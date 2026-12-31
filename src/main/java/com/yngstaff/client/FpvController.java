package com.yngstaff.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Local-only free camera tethered to the player's eye position. */
public final class FpvController {
    private static boolean active;
    private static World originWorld;
    private static Vec3d tetherOrigin = Vec3d.ZERO;
    private static Vec3d cameraPosition = Vec3d.ZERO;
    private static Vec3d frozenPlayerPosition = Vec3d.ZERO;
    private static float cameraYaw;
    private static float cameraPitch;
    private static float frozenPlayerYaw;
    private static float frozenPlayerPitch;

    private FpvController() {}

    public static boolean isActive() {
        return active;
    }

    public static void toggle(MinecraftClient client) {
        if (active) {
            active = false;
            originWorld = null;
            return;
        }
        if (client == null || client.player == null || client.world == null) return;

        ClientPlayerEntity player = client.player;
        active = true;
        originWorld = client.world;
        tetherOrigin = player.getEyePos();
        cameraPosition = tetherOrigin;
        cameraYaw = player.getYaw();
        cameraPitch = player.getPitch();
        frozenPlayerPosition = new Vec3d(player.getX(), player.getY(), player.getZ());
        frozenPlayerYaw = player.getYaw();
        frozenPlayerPitch = player.getPitch();
        player.setVelocity(Vec3d.ZERO);
    }

    public static void tick(MinecraftClient client) {
        if (!active) return;
        if (client == null || client.player == null || client.world == null || client.world != originWorld) {
            active = false;
            originWorld = null;
            return;
        }

        ClientPlayerEntity player = client.player;
        player.setPosition(frozenPlayerPosition);
        player.setVelocity(Vec3d.ZERO);
        player.setYaw(frozenPlayerYaw);
        player.setPitch(frozenPlayerPitch);

        double forward = (client.options.forwardKey.isPressed() ? 1.0 : 0.0)
                - (client.options.backKey.isPressed() ? 1.0 : 0.0);
        double strafe = (client.options.rightKey.isPressed() ? 1.0 : 0.0)
                - (client.options.leftKey.isPressed() ? 1.0 : 0.0);
        double vertical = (client.options.jumpKey.isPressed() ? 1.0 : 0.0)
                - (client.options.sneakKey.isPressed() ? 1.0 : 0.0);

        Vec3d direction = new Vec3d(
                -Math.sin(Math.toRadians(cameraYaw)) * forward + Math.cos(Math.toRadians(cameraYaw)) * strafe,
                vertical,
                Math.cos(Math.toRadians(cameraYaw)) * forward + Math.sin(Math.toRadians(cameraYaw)) * strafe);
        if (direction.lengthSquared() == 0.0) return;

        double speed = YngConfig.getInt("fpv.speed", 8, 1, 24) / 20.0;
        Vec3d desired = cameraPosition.add(direction.normalize().multiply(speed));
        double tetherRange = YngConfig.getInt("fpv.range", 32, 8, 128);
        Vec3d fromOrigin = desired.subtract(tetherOrigin);
        if (fromOrigin.lengthSquared() > tetherRange * tetherRange) {
            desired = tetherOrigin.add(fromOrigin.normalize().multiply(tetherRange));
        }

        BlockHitResult hit = client.world.raycast(new RaycastContext(cameraPosition, desired,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        cameraPosition = hit.getType() == HitResult.Type.BLOCK ? hit.getPos() : desired;
    }

    public static void lookDelta(double dx, double dy) {
        if (!active) return;
        cameraYaw += (float) (dx * 0.15);
        cameraPitch = Math.max(-90.0f, Math.min(90.0f, cameraPitch + (float) (dy * 0.15)));
    }

    public static Vec3d position() {
        return cameraPosition;
    }

    public static float yaw() {
        return cameraYaw;
    }

    public static float pitch() {
        return cameraPitch;
    }
}
