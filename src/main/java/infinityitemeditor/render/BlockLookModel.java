package infinityitemeditor.render;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.math.Quadrant;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.EndCubeSpecialRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The look of a block that has no item model, such as lava, water, fire or a nether portal. The
 * game draws an item whose {@code item_model} names one as the missing texture; this draws the
 * block itself, turned and sized like any other block item.
 */
public final class BlockLookModel implements ItemModel {
    /** The game tints water by biome; an item is in none, so it gets the usual blue. */
    private static final int WATER = 0xFF3F76E4;

    /** The same as the game's models/block/block.json. */
    private static final ItemTransforms TRANSFORMS;

    static {
        ItemTransform thirdPerson = transform(75, 45, 2.5f, 0.375f);
        TRANSFORMS = new ItemTransforms(thirdPerson, thirdPerson, transform(0, 225, 0, 0.4f), transform(0, 45, 0, 0.4f),
                ItemTransform.NO_TRANSFORM, transform(30, 225, 0, 0.625f), transform(0, 0, 3, 0.25f), transform(0, 0, 0, 0.5f),
                transform(0, 180, 0, 1));
    }

    private final ItemQuads quads;
    private final Supplier<Vector3fc[]> extents;
    private final ModelRenderProperties properties;
    private final int[] tints;
    private final boolean animated;

    private BlockLookModel(List<BakedQuad> quads, Material.Baked particle, int[] tints) {
        this.quads = ItemQuads.split(quads);
        this.extents = Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(quads));
        this.properties = properties(particle);
        this.tints = tints;
        this.animated = quads.stream().anyMatch(q -> q.materialInfo().sprite().contents().isAnimated());
    }

    /**
     * The look of the block with this ID, or null when there is no such block. {@code itemModels}
     * are the loaded item models, for blocks drawn like their item (wall banners).
     */
    public static @Nullable ItemModel create(Identifier id, ModelManager manager, BlockColors colors, Map<Identifier, ItemModel> itemModels) {
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block == null) return null;
        BlockState state = block.defaultBlockState();
        BlockStateModel model = manager.getBlockStateModelSet().get(state);

        if (block == Blocks.END_PORTAL) return endCube(RenderTypes.endPortal(), model.particleMaterial());
        if (block == Blocks.END_GATEWAY) return endCube(RenderTypes.endGateway(), model.particleMaterial());

        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(null));
            for (Direction side : Direction.values()) quads.addAll(part.getQuads(side));
        }
        if (!quads.isEmpty()) return new BlockLookModel(quads, model.particleMaterial(), tints(state, colors));

        if (!state.getFluidState().isEmpty()) {
            FluidModel fluid = manager.getFluidStateModelSet().get(state.getFluidState());
            return new BlockLookModel(cube(fluid.stillMaterial(), state.getLightEmission()), fluid.stillMaterial(),
                    fluid.tintSource() == null ? new int[0] : new int[]{WATER});
        }

        // A block with nothing to draw (cave air, a moving piston) has air's item, which draws nothing.
        return itemModels.get(BuiltInRegistries.ITEM.getKey(block.asItem()));
    }

    /** The end portal's stars move, and an inventory slot only redraws an item that says so. */
    private static ItemModel endCube(RenderType type, Material.Baked particle) {
        ItemModel cube = new SpecialModelWrapper<>(new EndCubeSpecialRenderer(type), properties(particle), new Matrix4f());
        return (output, item, resolver, displayContext, level, owner, seed) -> {
            cube.update(output, item, resolver, displayContext, level, owner, seed);
            output.setAnimated();
        };
    }

    private static int[] tints(BlockState state, BlockColors colors) {
        if (state.is(Blocks.WATER_CAULDRON)) return new int[]{WATER};
        List<BlockTintSource> sources = colors.getTintSources(state);
        int[] out = new int[sources.size()];
        for (int i = 0; i < out.length; i++) out[i] = sources.get(i).color(state);
        return out;
    }

    /** A full block with the texture on every side. */
    private static List<BakedQuad> cube(Material.Baked texture, int light) {
        Transparency transparency = texture.forceTranslucent() ? Transparency.TRANSLUCENT : texture.sprite().transparency();
        BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(texture, transparency, 0, null, light);
        ModelBaker.Interner plain = new ModelBaker.Interner() {
            @Override
            public Vector3fc vector(Vector3fc vector) {
                return vector;
            }

            @Override
            public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo material) {
                return material;
            }
        };
        List<BakedQuad> out = new ArrayList<>();
        for (Direction side : Direction.values()) {
            out.add(FaceBakery.bakeQuad(plain, new Vector3f(0, 0, 0), new Vector3f(16, 16, 16), new CuboidFace.UVs(0, 0, 16, 16),
                    Quadrant.R0, info, side, BlockModelRotation.IDENTITY, null));
        }
        return out;
    }

    private static ModelRenderProperties properties(Material.Baked particle) {
        return new ModelRenderProperties(true, particle, TRANSFORMS);
    }

    private static ItemTransform transform(float rotX, float rotY, float up, float scale) {
        return new ItemTransform(new Vector3f(rotX, rotY, 0), new Vector3f(0, up / 16, 0), new Vector3f(scale, scale, scale));
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext displayContext,
            @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        output.appendModelIdentityElement(this);
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        if (item.hasFoil()) {
            layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
            output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
        }
        for (int tint : tints) layer.tintLayers().add(tint);
        layer.setExtents(extents);
        properties.applyToLayer(layer, displayContext);
        layer.setQuads(quads);
        if (animated || item.hasFoil()) output.setAnimated();
    }
}
