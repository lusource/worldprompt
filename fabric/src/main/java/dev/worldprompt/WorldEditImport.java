package dev.worldprompt;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.fabric.FabricAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

final class WorldEditImport {
    private WorldEditImport() {}
    static void copy(ServerPlayer player, PromptManager manager) {
        var adapter = FabricAdapter.get();
        var session = WorldEdit.getInstance().getSessionManager().get(adapter.fromNativePlayer(player));
        try {
            var region = session.getSelection(adapter.fromNativeWorld(player.level()));
            if (!(region instanceof CuboidRegion)) throw new IllegalArgumentException("WorldEdit の直方体を選択してください。");
            var box = manager.replaceSelection(player, pos(region.getMinimumPoint()), pos(region.getMaximumPoint()));
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("WorldEdit → WorldPrompt | "
                    + box.width() + " × " + box.height() + " × " + box.length()));
        } catch (IncompleteRegionException e) {
            throw new IllegalArgumentException("現在のワールドで WorldEdit の2点を指定してください。");
        }
    }
    private static BlockPos pos(BlockVector3 p) { return new BlockPos(p.x(), p.y(), p.z()); }
}
