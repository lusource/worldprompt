package dev.worldprompt;

import net.minecraft.core.BlockPos;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WandTest {
    private static final BlockPos A = new BlockPos(-5, -10, 2);
    private static final BlockPos B = new BlockPos(4, -10, 5);

    @Test void flatGround() {
        var next = Wand.resized(new Selection(null, A, B), 30, 0);
        assertEquals(A, next[0]);
        assertEquals(B.above(29), next[1]);
        assertEquals(1200, new Selection(null, next[0], next[1]).bounds(1200).volume());
        assertThrows(IllegalArgumentException.class, () -> new Selection(null, next[0], next[1]).bounds(1199));
    }
    @Test void highFirst() {
        var s = new Selection(null, A.above(4), B);
        assertArrayEquals(new BlockPos[]{A.above(5), B}, Wand.resized(s, 0, 1));
        assertArrayEquals(new BlockPos[]{A.above(3), B}, Wand.resized(s, 0, -1));
        assertArrayEquals(new BlockPos[]{A, B}, Wand.resized(s, 1, 0));
    }
    @Test void lowerLimitAndOverflow() {
        assertThrows(IllegalArgumentException.class, () -> Wand.resized(new Selection(null,A,B),0,-1));
        assertThrows(ArithmeticException.class, () -> Wand.resized(
                new Selection(null,A.above(20),B.above(20)), Integer.MAX_VALUE,0));
    }
    @Test void ordinaryAxesIgnored() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // Unit tests have no data-pack reload. Bind minimal item data for marker round-trips.
        for (var item : java.util.List.of(Items.WOODEN_AXE, Items.BLAZE_ROD, Items.AIR)) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) holder.bindComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
        }
        assertFalse(Wand.marked(new ItemStack(Items.WOODEN_AXE)));
        assertTrue(Wand.marked(Wand.create(false).copy()));
    }
}
