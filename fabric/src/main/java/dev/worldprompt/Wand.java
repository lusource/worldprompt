package dev.worldprompt;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

public final class Wand {
    private static final String KEY = "worldprompt:wand";
    private Wand() {}

    public static boolean marked(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return (stack.getItem() == Items.WOODEN_AXE || stack.getItem() == Items.BLAZE_ROD) && data != null && data.copyTag().getBooleanOr(KEY, false);
    }

    static ItemStack create(boolean worldEdit) {
        var stack = new ItemStack(worldEdit ? Items.BLAZE_ROD : Items.WOODEN_AXE);
        var tag = new CompoundTag();
        tag.putBoolean(KEY, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("WorldPrompt Wand"));
        return stack;
    }

    static void listen() {
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> click(player, hand, pos, true));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> click(player, hand, hit.getBlockPos(), false));
    }

    private static InteractionResult click(Player player, InteractionHand hand, BlockPos pos, boolean first) {
        if (hand != InteractionHand.MAIN_HAND || !marked(player.getMainHandItem())) return InteractionResult.PASS;
        if (player.isSpectator()) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer serverPlayer) {
            var source = serverPlayer.createCommandSourceStack();
            if (WorldPrompt.manager != null && WorldPrompt.allowed(first ? "pos1" : "pos2").test(source))
                WorldPrompt.manager.corner(serverPlayer, first, pos);
            else source.sendFailure(Component.literal("WorldPrompt unavailable or selection denied."));
        }
        return InteractionResult.SUCCESS;
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("wp");
        var both = WorldPrompt.allowed("pos1").and(WorldPrompt.allowed("pos2"));
        root.then(Commands.literal("wand").requires(both).executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (!player.isCreative() && !WorldPrompt.allowed("prompt").test(ctx.getSource())) {
                ctx.getSource().sendFailure(Component.literal("Creative mode or prompt permission required."));
                return 0;
            }
            var inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (marked(inv.getItem(i))) {
                    player.sendSystemMessage(Component.literal("Wand は既にインベントリにあります。"));
                    return 1;
                }
            }
            if (!inv.add(create(FabricLoader.getInstance().isModLoaded("worldedit")))) {
                ctx.getSource().sendFailure(Component.literal("空きスロットが必要です。"));
                return 0;
            }
            player.sendSystemMessage(Component.literal("Wand | 左クリック 始点 · 右クリック 終点 · Shift+ホイール 高さ"));
            return 1;
        }));
        root.then(Commands.literal("import").requires(both).executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (!FabricLoader.getInstance().isModLoaded("worldedit") || WorldPrompt.manager == null) {
                ctx.getSource().sendFailure(Component.literal("WorldEdit or WorldPrompt unavailable."));
                return 0;
            }
            try {
                WorldEditImport.copy(player, WorldPrompt.manager);
                return 1;
            } catch (IllegalArgumentException ex) {
                ctx.getSource().sendFailure(Component.literal(ex.getMessage()));
            } catch (LinkageError ex) {
                ctx.getSource().sendFailure(Component.literal("Incompatible WorldEdit. Use /wp wand."));
            }
            return 0;
        }));
        var height = Commands.literal("height").requires(both);
        height.then(Commands.argument("blocks", IntegerArgumentType.integer(1))
                .executes(ctx -> resize(ctx.getSource(), IntegerArgumentType.getInteger(ctx,"blocks"), 0)));
        for (int delta : new int[]{-1, 1})
            height.then(Commands.literal(delta > 0 ? "up" : "down").executes(ctx -> resize(ctx.getSource(), 0, delta)));
        root.then(height);
        dispatcher.register(root);
    }

    static BlockPos[] resized(Selection s, int height, int delta) {
        var a = s.a();
        var b = s.b();
        boolean reverse = a.getY() > b.getY();
        var top = reverse ? a : b;
        var bottom = reverse ? b : a;
        int y = delta == 0 ? Math.addExact(bottom.getY(), height - 1) : Math.addExact(top.getY(), delta);
        if (y < bottom.getY()) throw new IllegalArgumentException("Minimum height is 1.");
        top = new BlockPos(top.getX(), y, top.getZ());
        return reverse ? new BlockPos[]{top, bottom} : new BlockPos[]{bottom, top};
    }

    private static int resize(CommandSourceStack source, int height, int delta)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var manager = WorldPrompt.manager;
        try {
            if (manager == null) throw new IllegalArgumentException("WorldPrompt unavailable.");
            var corners = resized(manager.currentSelection(player), height, delta);
            var box = manager.replaceSelection(player, corners[0], corners[1]);
            player.sendSystemMessage(Component.literal("WorldPrompt | " + box.width() + " × " + box.height()
                    + " × " + box.length() + " (" + box.volume() + ")"), true);
            return 1;
        } catch (IllegalArgumentException | ArithmeticException ex) {
            source.sendFailure(Component.literal(ex.getMessage()));
            return 0;
        }
    }
}
