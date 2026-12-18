package dev.clowngrief;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ClownGriefMod implements ModInitializer {

    private static final int PORTAL_COUNT = 70;
    private static final int CARTS_PER_PORTAL = 5;
    private static final int Y_STEP = 3;           // 70 different levels * 3 = ~210 blocks of height
    private static final int DEFAULT_RADIUS = 50;  // scatter radius around x/z

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            register(dispatcher, "ClownGrief");
            register(dispatcher, "clowngrief");
        });
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher, String name) {
        dispatcher.register(
            CommandManager.literal(name)
                // operators only (permission level 2)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(CommandManager.argument("x", IntegerArgumentType.integer())
                    .then(CommandManager.argument("z", IntegerArgumentType.integer())
                        // /ClownGrief <x> <z>
                        .executes(ctx -> run(ctx, DEFAULT_RADIUS))
                        // /ClownGrief <x> <z> <radius>
                        .then(CommandManager.argument("radius", IntegerArgumentType.integer(5, 500))
                            .executes(ctx -> run(ctx, IntegerArgumentType.getInteger(ctx, "radius"))))))
        );
    }

    private static int run(CommandContext<ServerCommandSource> ctx, int radius) {
        ServerCommandSource source = ctx.getSource();
        ServerWorld world = source.getWorld();
        int x = IntegerArgumentType.getInteger(ctx, "x");
        int z = IntegerArgumentType.getInteger(ctx, "z");

        int minY = world.getBottomY() + 2;
        int maxY = world.getBottomY() + world.getHeight() - 8;
        int step = Y_STEP;
        // shrink the spacing if the dimension is too short for 70 levels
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
            int px = x;
            int pz = z;
            for (int tries = 0; tries < 60; tries++) {
                px = x + random.nextInt(radius * 2 + 1) - radius;
                pz = z + random.nextInt(radius * 2 + 1) - radius;
                if (!overlaps(placed, px, py, pz)) {
                    break;
                }
            }
            placed.add(new int[]{px, py, pz});

            buildPortal(world, px, py, pz);

            for (int c = 0; c < CARTS_PER_PORTAL; c++) {
                Entity cart = EntityType.TNT_MINECART.create(world, SpawnReason.COMMAND);
                if (cart == null) {
                    continue;
                }
                cart.setPosition(px + 1.5 + random.nextDouble(), py + 1.0, pz + 0.5);
                cart.setVelocity(new Vec3d(
                    (random.nextDouble() - 0.5) * 0.6,
                    0.15 + random.nextDouble() * 0.2,
                    (random.nextBoolean() ? 1 : -1) * (0.2 + random.nextDouble() * 0.4)
                ));
                world.spawnEntity(cart);
                carts++;
            }
        }

        final int total = carts;
        final int topY = minY + (PORTAL_COUNT - 1) * step;
        source.sendFeedback(() -> Text.literal(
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

    /** 4 wide x 5 tall obsidian frame (X axis) with portal blocks inside. Origin = bottom-left corner. */
    private static void buildPortal(ServerWorld world, int ox, int oy, int oz) {
        BlockState obsidian = Blocks.OBSIDIAN.getDefaultState();
        BlockState portal = Blocks.NETHER_PORTAL.getDefaultState()
            .with(NetherPortalBlock.AXIS, Direction.Axis.X);

        for (int dx = 0; dx < 4; dx++) {
            for (int dy = 0; dy < 5; dy++) {
                boolean edge = dx == 0 || dx == 3 || dy == 0 || dy == 4;
                world.setBlockState(new BlockPos(ox + dx, oy + dy, oz), edge ? obsidian : portal,
                    Block.NOTIFY_LISTENERS);
            }
        }
    }
}
