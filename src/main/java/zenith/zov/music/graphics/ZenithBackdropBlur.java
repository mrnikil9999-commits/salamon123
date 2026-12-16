package zenith.zov.music.graphics;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.GpuFormat;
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
 * Zenith's original masked radial glass blur, 26.3 render-extraction port.
 * Makes a separate snapshot of the main render target before sampling it,
 * avoiding undefined read/write feedback on the active framebuffer.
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

    private static TextureTarget snapshot;
    private static long lastCaptureMs = -1;
    private static boolean disabled;
    private static boolean warned;

    private ZenithBackdropBlur() {}

    public static void render(GuiGraphicsExtractor g,float x,float y,float width,float height,
                              float cornerRadius,int tint,float opacity) {
        if(disabled || opacity <= 0.005f || width <= 0 || height <= 0) return;
        try {
            Minecraft mc=Minecraft.getInstance();
            var main=mc.gameRenderer.mainRenderTarget();
            if(main == null || main.width < 1 || main.height < 1 || main.getColorTextureView() == null) return;
            if(snapshot == null || snapshot.width != main.width || snapshot.height != main.height) {
                if(snapshot != null) snapshot.destroyBuffers();
                snapshot=new TextureTarget("zenith_music_glass",main.width,main.height,GpuFormat.RGBA8_UNORM,null);
                lastCaptureMs=-1;
            }
            // One copy per rendering frame, shared by compact island and expanded card.
            long now=System.nanoTime();
            if(lastCaptureMs<0 || now-lastCaptureMs>3_000_000L) {
                RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                    main.getColorTextureView().texture(),
                    snapshot.getColorTextureView().texture(),0,0,0,0,0,main.width,main.height);
                lastCaptureMs=now;
            }
            var textureView=snapshot.getColorTextureView();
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
            disabled=true;
            if(!warned) {
                warned=true;
                System.err.println("[ZenithMusic] GPU backdrop capture unsupported; glass blur disabled (rounded island remains): "+e);
            }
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
