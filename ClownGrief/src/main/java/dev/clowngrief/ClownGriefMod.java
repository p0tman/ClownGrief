package dev.clowngrief;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ClownGriefMod implements ModInitializer {

    private static final int PORTAL_COUNT = 70;
    private static final int CARTS_PER_PORTAL = 5;
    private static final int Y_STEP = 3;            // 70 distinct levels * 3 = ~210 blocks of height
    private static final int DEFAULT_RADIUS = 50;   // scatter radius around x/z

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            register(dispatcher, "ClownGrief");
            register(dispatcher, "clowngrief");
        });
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        dispatcher.register(
            Commands.literal(name)
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("x", IntegerArgumentType.integer())
                    .then(Commands.argument("z", IntegerArgumentType.integer())
                        // /ClownGrief <x> <z>
                        .executes(ctx -> run(ctx, DEFAULT_RADIUS))
                        // /ClownGrief <x> <z> <radius>
                        .then(Commands.argument("radius", IntegerArgumentType.integer(5, 500))
                            .executes(ctx -> run(ctx, IntegerArgumentType.getInteger(ctx, "radius"))))))
        );
    }

    private static int run(CommandContext<CommandSourceStack> ctx, int radius) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int z = IntegerArgumentType.getInteger(ctx, "z");

        int minY = level.getMinY() + 2;
        int maxY = level.getMaxY() - 8;
        int step = Y_STEP;
        if (minY + (PORTAL_COUNT - 1) * step > maxY) {
            step = Math.max(1, (maxY - minY) / (PORTAL_COUNT - 1));
        }

        // 70 different Y levels, shuffled so portals are scattered up and down
        List<Integer> yLevels = new ArrayList<>();
        for (int i = 0; i < PORTAL_COUNT; i++) {
            yLevels.add(minY + i * step);
        }
        Random random = new Random();
        Collections.shuffle(yLevels, random);

        List<int[]> placed = new ArrayList<>();
        int carts = 0;

        for (int i = 0; i < PORTAL_COUNT; i++) {
            int py = yLevels.get(i);

            // random X/Z around the target, avoiding overlap with portals at similar height
            int px = x, pz = z;
            for (int tries = 0; tries < 60; tries++) {
                px = x + random.nextInt(radius * 2 + 1) - radius;
                pz = z + random.nextInt(radius * 2 + 1) - radius;
                if (!overlaps(placed, px, py, pz)) break;
            }
            placed.add(new int[]{px, py, pz});

            buildPortal(level, px, py, pz);

            for (int c = 0; c < CARTS_PER_PORTAL; c++) {
                Entity cart = EntityType.TNT_MINECART.create(level, EntitySpawnReason.COMMAND);
                if (cart == null) continue;
                cart.setPos(px + 1.5 + random.nextDouble(), py + 1.0, pz + 0.5);
                cart.setDeltaMovement(new Vec3(
                    (random.nextDouble() - 0.5) * 0.6,
                    0.15 + random.nextDouble() * 0.2,
                    (random.nextBoolean() ? 1 : -1) * (0.2 + random.nextDouble() * 0.4)
                ));
                level.addFreshEntity(cart);
                carts++;
            }
        }

        final int total = carts;
        final int topY = minY + (PORTAL_COUNT - 1) * step;
        source.sendSuccess(() -> Component.literal(
            "ClownGrief: scattered " + PORTAL_COUNT + " portals (radius " + radius + ", y " + minY
                + " to " + topY + ") and spawned " + total + " TNT minecarts."), true);
        return total;
    }

    private static boolean overlaps(List<int[]> placed, int px, int py, int pz) {
        for (int[] p : placed) {
            if (Math.abs(p[1] - py) < 6 && Math.abs(p[0] - px) < 6 && Math.abs(p[2] - pz) < 3) {
                return true;
            }
        }
        return false;
    }

    /** 4 wide x 5 tall obsidian frame (X axis) with portal blocks inside. */
    private static void buildPortal(ServerLevel level, int ox, int oy, int oz) {
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState portal = Blocks.NETHER_PORTAL.defaultBlockState()
            .setValue(NetherPortalBlock.AXIS, Direction.Axis.X);

        for (int dx = 0; dx < 4; dx++) {
            for (int dy = 0; dy < 5; dy++) {
                boolean edge = dx == 0 || dx == 3 || dy == 0 || dy == 4;
                level.setBlock(new BlockPos(ox + dx, oy + dy, oz), edge ? obsidian : portal, 2);
            }
        }
    }
}
