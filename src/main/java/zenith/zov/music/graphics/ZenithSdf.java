package zenith.zov.music.graphics;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import zenith.zov.music.mixin.GuiGraphicsExtractorAccessor;

/**
 * Zenith SDF squircle renderer for Minecraft 26.3's deferred GUI pipeline.
 * UV carries radius-normalized distances; the fragment shader is derived from
 * the superellipse distance field in Zenith's original squircle/fragment.fsh.
 * This is safe for both OpenGL and Vulkan; no raw GL calls, custom uniforms or
 * frame-buffer access in the extraction phase.
 */
public final class ZenithSdf {
    private static final Identifier SHADER =
            Identifier.fromNamespaceAndPath("zenithmusic", "core/zenith_squircle");

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("zenithmusic", "pipeline/zenith_squircle"))
            .withVertexShader(SHADER)
            .withFragmentShader(SHADER)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build();

    private static final RenderPipeline TEXTURE_PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("zenithmusic", "pipeline/zenith_squircle_texture"))
            .withVertexShader(SHADER)
            .withFragmentShader(Identifier.fromNamespaceAndPath("zenithmusic", "core/zenith_squircle_texture"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build();

    private ZenithSdf() {}

    public static void texture(GuiGraphicsExtractor g, Identifier textureId,
                               float x, float y, float w, float h, float radius, int color) {
        if (w <= 0f || h <= 0f || (color >>> 24) == 0) return;
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(textureId);
        if (texture == null) return;
        float r = Math.max(.02f, Math.min(radius, Math.min(w,h)*0.5f));
        Matrix3x2fc pose = new Matrix3x2f(g.pose());
        ScreenRectangle b = new ScreenRectangle((int)Math.floor(x), (int)Math.floor(y),
                (int)Math.ceil(w)+2, (int)Math.ceil(h)+2).transformMaxBounds(pose);
        ((GuiGraphicsExtractorAccessor)g).zenithmusic$getGuiRenderState()
                .addGuiElement(new TexturedElement(pose, x, y, x+w, y+h, r, color,
                        texture.getTextureView(), texture.getSampler(), b));
    }

    private record TexturedElement(Matrix3x2fc pose, float x0,float y0,float x1,float y1,
                                   float radius,int color,GpuTextureView view,GpuSampler sampler,
                                   ScreenRectangle bounds) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return TEXTURE_PIPELINE; }
        @Override public TextureSetup textureSetup() { return TextureSetup.singleTexture(view,sampler); }
        @Override public ScreenRectangle scissorArea() { return null; }
        @Override public void buildVertices(VertexConsumer out) {
            float u=(x1-x0)*.5f/radius, v=(y1-y0)*.5f/radius;
            out.addVertexWith2DPose(pose,x0,y0).setUv(-u,-v).setColor(color);
            out.addVertexWith2DPose(pose,x0,y1).setUv(-u,v).setColor(color);
            out.addVertexWith2DPose(pose,x1,y1).setUv(u,v).setColor(color);
            out.addVertexWith2DPose(pose,x1,y0).setUv(u,-v).setColor(color);
        }
    }


    public static void rect(GuiGraphicsExtractor g, float x, float y, float w, float h,
                            float radius, int color) {
        if (w <= 0f || h <= 0f || (color >>> 24) == 0) return;
        float r = Math.max(.02f, Math.min(radius, Math.min(w,h)*0.5f));
        Matrix3x2fc pose = new Matrix3x2f(g.pose());
        ScreenRectangle b = new ScreenRectangle((int)Math.floor(x), (int)Math.floor(y),
                (int)Math.ceil(w)+2, (int)Math.ceil(h)+2).transformMaxBounds(pose);
        ((GuiGraphicsExtractorAccessor)g).zenithmusic$getGuiRenderState()
                .addGuiElement(new Element(pose, x, y, x+w, y+h, r, color, b));
    }

    private record Element(Matrix3x2fc pose, float x0, float y0, float x1, float y1,
                           float radius, int color, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return PIPELINE; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public ScreenRectangle scissorArea() { return null; }

        @Override public void buildVertices(VertexConsumer out) {
            float u = (x1-x0)*0.5f/radius;
            float v = (y1-y0)*0.5f/radius;
            out.addVertexWith2DPose(pose,x0,y0).setUv(-u,-v).setColor(color);
            out.addVertexWith2DPose(pose,x0,y1).setUv(-u,v).setColor(color);
            out.addVertexWith2DPose(pose,x1,y1).setUv(u,v).setColor(color);
            out.addVertexWith2DPose(pose,x1,y0).setUv(u,-v).setColor(color);
        }
    }
}
