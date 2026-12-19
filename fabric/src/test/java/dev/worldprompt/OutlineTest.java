package dev.worldprompt;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OutlineTest {
    private static final Identifier DIM = Identifier.fromNamespaceAndPath("test", "level");
    @Test void partialCompleteAndJob() {
        var a = new BlockPos(40, -5, 8);
        var b = new BlockPos(-20, 90, 0);
        check(new OutlinePacket(DIM, "", a, null), 1);
        check(new OutlinePacket(DIM, "", null, b), 1);
        check(new OutlinePacket(DIM, "", a, b), 3);
        check(new OutlinePacket(DIM, "job-id", a, b), 1);
    }
    private void check(OutlinePacket p, int expected) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            p.write(buf);
            assertEquals(p, OutlinePacket.read(buf));
            assertEquals(0, buf.readableBytes());
        } finally { buf.release(); }
        var collector = new SimpleGizmoCollector();
        try (var ignored = Gizmos.withCollector(collector)) { OutlineClient.draw(p); }
        assertEquals(expected, collector.getGizmos().size());
        assertTrue(collector.getGizmos().stream().allMatch(g -> g.isAlwaysOnTop()));
    }
}
