package dev.worldprompt;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;

/** Minecraft collects tick gizmos and renders them every frame in world space. */
public final class OutlineClient implements ClientModInitializer {
    private record Active(OutlinePacket packet, long expires) {}
    private final Map<String, Active> boxes = new HashMap<>();
    private long tick;
    private boolean visible = true;

    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("wpoutline")
                        .executes(ctx -> {
                            visible = !visible;
                            ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(
                                    visible ? "WorldPrompt 枠表示 ON" : "WorldPrompt 枠表示 OFF"));
                            return 1;
                        })));
        ClientPlayNetworking.registerGlobalReceiver(OutlinePacket.TYPE, (packet, context) -> {
            if (boxes.size() < 128 || boxes.containsKey(packet.job()) || packet.job().isEmpty())
                boxes.put(packet.job(), new Active(packet, tick + (packet.job().isEmpty() ? 65 : 25)));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> boxes.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.isPaused()) return;
            tick++;
            boxes.values().removeIf(entry -> entry.expires() < tick
                    || !entry.packet().dimension().equals(client.level.dimension().identifier()));
            if (!visible) return;
            for (var entry : boxes.values()) draw(entry.packet());
        });
    }

    static void draw(OutlinePacket p) {
        boolean current = p.job().isEmpty();
        if (p.a() != null && p.b() != null) {
            var bounds = AABB.encapsulatingFullBlocks(p.a(), p.b()).inflate(current ? 0.008 : 0.022);
            Gizmos.cuboid(bounds, GizmoStyle.stroke(current ? 0xFF39E5FF : 0xFFFFBB44, 2.5f)).setAlwaysOnTop();
        }
        if (!current) return;
        if (p.a() != null) Gizmos.cuboid(new AABB(p.a()).inflate(0.03), GizmoStyle.stroke(0xFF56FF87, 4f)).setAlwaysOnTop();
        if (p.b() != null) Gizmos.cuboid(new AABB(p.b()).inflate(0.03), GizmoStyle.stroke(0xFFFF6387, 4f)).setAlwaysOnTop();
    }
}
