package zenith.zov.music.graphics;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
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
 * SDF-masked final composition of the original multi-pass Kawase result.
 * ZenithKawase renders into a separate persistent GPU target and never
 * overwrites the world framebuffer, so the background remains sharp.
 */
public final class ZenithBackdropBlur {
    private static final Identifier SHADER = Identifier.fromNamespaceAndPath("zenithmusic","core/zenith_glass_blur");

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
       .withLocation(Identifier.fromNamespaceAndPath("zenithmusic","pipeline/zenith_glass_blur"))
       .withVertexShader(SHADER)
       .withFragmentShader(SHADER)
       .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR)
       .withBindGroupLayout(BindGroupLayouts.GLOBALS)
       .withBindGroupLayout(BindGroupLayouts.PROJECTION)
       .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
       .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
       .withPrimitiveTopology(PrimitiveTopology.QUADS)
       .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
       .withCull(false)
       .build();


    private ZenithBackdropBlur() {}

    public static void render(GuiGraphicsExtractor g,float x,float y,float width,float height,
                              float cornerRadius,int tint,float opacity) {
        if(opacity <= 0.005f || width <= 0 || height <= 0) return;
        try {
            // Four-pass Zenith dual-Kawase blur, sampled by a rounded SDF mask.
            GpuTextureView textureView=ZenithKawase.capture(Minecraft.getInstance());
            if(textureView==null) return;
            GpuSampler sampler=RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
            float radius=Math.max(.02f,Math.min(cornerRadius,Math.min(width,height)*.5f));
            Matrix3x2fc pose=new Matrix3x2f(g.pose());
            ScreenRectangle bounds=new ScreenRectangle((int)Math.floor(x),(int)Math.floor(y),
                (int)Math.ceil(width)+2,(int)Math.ceil(height)+2).transformMaxBounds(pose);
            ((GuiGraphicsExtractorAccessor)g).zenithmusic$getGuiRenderState()
                .addGuiElement(new Element(pose,x,y,x+width,y+height,radius,
                    ((int)(Math.min(1f,opacity)*255f)<<24)|(tint & 0x00ffffff),
                    textureView,sampler,bounds));
        } catch(Throwable e) {
            System.err.println("[ZenithMusic] Kawase glass composite skipped: " + e);
        }
    }

    private record Element(Matrix3x2fc pose,float x0,float y0,float x1,float y1,float radius,
                           int color,GpuTextureView view,GpuSampler sampler,
                           ScreenRectangle bounds) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return PIPELINE; }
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
}
