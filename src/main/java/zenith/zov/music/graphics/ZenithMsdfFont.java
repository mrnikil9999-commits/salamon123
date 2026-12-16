package zenith.zov.music.graphics;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import zenith.zov.music.mixin.GuiGraphicsExtractorAccessor;
import zenith.zov.music.ZenithMusicClient;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zenith 1.21.8 MTSDF font metrics / kerning and median-distance fragment
 * shader, ported to the Minecraft 26.3 deferred GUI pipeline.
 *
 * The font bitmap + JSON are original copyright-controlled Zenith assets.
 * They are loaded from assets/zenithmusic/fonts/msdf and
 * assets/zenithmusic/textures/fonts/msdf when supplied; no bundled font
 * substitution is claimed to be the original. Missing atlas falls back
 * to Minecraft's font rather than crashing the game.
 */
public final class ZenithMsdfFont {
    public enum Weight { BOLD("bold"), REGULAR("regular"), MEDIUM("medium"), SEMIBOLD("semibold"), ROUNDBOLD("roundbold"), ICONS("icons");
        final String path;
        Weight(String path) { this.path=path; }
    }

    private record Glyph(float advance, float planeLeft, float planeTop, float planeRight, float planeBottom,
                         float atlasLeft, float atlasTop, float atlasRight, float atlasBottom, boolean ink) {}
    private record Quad(float x0,float y0,float x1,float y1,float u0,float v0,float u1,float v1) {}

    private static final Identifier SHADER=Identifier.fromNamespaceAndPath("zenithmusic","core/zenith_msdf");
    private static final RenderPipeline PIPELINE=RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("zenithmusic","pipeline/zenith_msdf"))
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

    // Original Zenith font metrics stay unchanged. A CPU-rasterized MSDF mask is used
    // with Minecraft's proven textured GUI pipeline to avoid white glyph quads on
    // drivers where the 26.3 custom MTSDF pipeline samples the wrong texture.
    private static final Map<Weight,Atlas> CACHE=new HashMap<>();
    private static final Map<Weight,DynamicTexture> FONT_TEXTURES=new HashMap<>();
    private static final Map<Weight,Boolean> CHECKED=new HashMap<>();

    private static final class Atlas {
        final Map<Integer,Glyph> glyphs=new HashMap<>();
        final Map<Long,Float> kernings=new HashMap<>();
        final float width,height;
        final Identifier textureId;
        Atlas(float width,float height,Identifier textureId) {
            this.width=width;this.height=height;this.textureId=textureId;
        }
    }

    private ZenithMsdfFont() {}
    private static synchronized Atlas font(Weight weight) {
        if(CHECKED.containsKey(weight)) return CACHE.get(weight);
        CHECKED.put(weight,true);
        String path="/assets/zenithmusic/fonts/msdf/"+weight.path+".json";
        try(InputStream in=ZenithMsdfFont.class.getResourceAsStream(path)) {
            if(in==null) return null;
            JsonObject root=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject info=root.getAsJsonObject("atlas");
            Atlas a=new Atlas(info.get("width").getAsFloat(),info.get("height").getAsFloat(),
                Identifier.fromNamespaceAndPath("zenithmusic","fonts/msdf/"+weight.path));
            JsonArray glyphs=root.getAsJsonArray("glyphs");
            for(var item:glyphs) {
                JsonObject itemObj=item.getAsJsonObject();
                int cp=itemObj.get("unicode").getAsInt();
                float adv=itemObj.get("advance").getAsFloat();
                JsonObject p=itemObj.has("planeBounds")?itemObj.getAsJsonObject("planeBounds"):null;
                JsonObject uv=itemObj.has("atlasBounds")?itemObj.getAsJsonObject("atlasBounds"):null;
                a.glyphs.put(cp,new Glyph(adv,
                    val(p,"left"),val(p,"top"),val(p,"right"),val(p,"bottom"),
                    val(uv,"left"),val(uv,"top"),val(uv,"right"),val(uv,"bottom"),p!=null&&uv!=null));
            }
            if(root.has("kerning") && root.get("kerning").isJsonArray()) {
                for(var item:root.getAsJsonArray("kerning")) {
                    JsonObject k=item.getAsJsonObject();
                    long key=((long)k.get("unicode1").getAsInt()<<32)|(k.get("unicode2").getAsLong() & 0xffffffffL);
                    a.kernings.put(key,k.get("advance").getAsFloat());
                }
            }
            // Explicit texture registration avoids depending on vanilla's implicit
            // texture-path rewriting, which changed across Minecraft versions.
            String png="/assets/zenithmusic/textures/fonts/msdf/"+weight.path+".png";
            try (InputStream source=ZenithMsdfFont.class.getResourceAsStream(png)) {
                if(source==null) return null;
                NativeImage bitmap=NativeImage.read(source);
                if(bitmap.getWidth()<1 || bitmap.getHeight()<1 || bitmap.getWidth()>4096 || bitmap.getHeight()>4096) {
                    bitmap.close();
                    return null;
                }
                // The original PNG is a four-channel multi-channel signed distance
                // field (not conventional RGBA). Convert it once to a white glyph
                // coverage mask instead of drawing each glyph as a white rectangle.
                // Keep all original atlas bounds/kerning so the font remains Zenith.
                NativeImage mask=toCoverageMask(bitmap);
                bitmap.close();
                DynamicTexture texture=new DynamicTexture(() -> "Zenith MSDF rasterized "+weight.path,mask);
                Minecraft.getInstance().getTextureManager().register(a.textureId,texture);
                FONT_TEXTURES.put(weight,texture);
            }
            CACHE.put(weight,a);
            return a;
        }catch(Exception e) {
            System.err.println("[ZenithMusic] Error parsing original MSDF atlas "+weight.path+": "+e);
            return null;
        }
    }
    /**
     * Recreates the source MSDF shader's median(rgb) / alpha mixture in a
     * dynamically uploaded texture. Transparent background makes it impossible
     * for the rasterizer to turn the glyph's entire bounding rectangle white.
     * Mojang's NativeImage uses ARGB pixel layout on Minecraft 26.3.
     */
    private static NativeImage toCoverageMask(NativeImage original) {
        int w=original.getWidth(),h=original.getHeight();
        NativeImage out=new NativeImage(w,h,false);
        for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
            int p=original.getPixel(x,y);
            float red=((p>>16)&255)/255f;
            float green=((p>>8)&255)/255f;
            float blue=(p&255)/255f;
            float sourceAlpha=((p>>>24)&255)/255f;
            float median=Math.max(Math.min(red,green),Math.min(Math.max(red,green),blue));
            float d=(median*.72f+sourceAlpha*.28f)-.40f;
            // Smoothstep across the contour with a generous fractional-pixel
            // AA radius; the sampler performs additional bilinear filtering.
            float a=Math.max(0f,Math.min(1f,(d+.12f)/.24f));
            a=a*a*(3f-2f*a);
            int alpha=Math.round(a*255f);
            out.setPixel(x,y,(alpha<<24)|0x00ffffff);
        }
        return out;
    }

    private static float val(JsonObject o,String key) { return o==null?0:o.get(key).getAsFloat(); }

    public static boolean available(Weight weight) { return font(weight)!=null; }

    /** Original glyph-advance and kerning units; fontSize is in GUI pixels. */
    public static float width(String s,Weight weight,float fontSize) {
        Atlas font=font(weight);
        if(font==null || !supports(font,s) || (ZenithMusicClient.config!=null && !ZenithMusicClient.config.useOriginalFont))
            return Minecraft.getInstance().font.width(s)*fontSize/9f;
        float sum=0;
        int previous=-1;
        for(int p=0;p<s.length();) {
            int cp=s.codePointAt(p);p+=Character.charCount(cp);
            Glyph g=font.glyphs.get(cp);
            if(g==null) continue;
            if(previous!=-1) {
                long key=((long)previous<<32)|(cp & 0xffffffffL);
                sum+=font.kernings.getOrDefault(key,0f)*fontSize;
            }
            sum+=g.advance*fontSize;
            previous=cp;
        }
        return sum;
    }

    private static boolean supports(Atlas font, String text) {
        for(int p=0;p<text.length();) {
            int cp=text.codePointAt(p);p+=Character.charCount(cp);
            if(cp=='§') { if(p<text.length())p++;continue; }
            if(!font.glyphs.containsKey(cp)) return false;
        }
        return true;
    }

    private static void fallback(GuiGraphicsExtractor g,String text,float x,float y,float size,int color) {
        float scale=size/9f;
        g.pose().pushMatrix();
        g.pose().translate(x,y);
        g.pose().scale(scale,scale);
        g.text(Minecraft.getInstance().font,text,0,0,color,false);
        g.pose().popMatrix();
    }

    public static void draw(GuiGraphicsExtractor g,Weight weight,String text,
                            float x,float y,float size,int argb) {
        if(text==null || text.isEmpty() || (argb>>>24)==0) return;
        Atlas font=font(weight);
        if(font==null || !supports(font,text) || (ZenithMusicClient.config!=null && !ZenithMusicClient.config.useOriginalFont)) {
            fallback(g,text,x,y,size,argb);
            return;
        }
        var texture=Minecraft.getInstance().getTextureManager().getTexture(font.textureId);
        if(texture==null) { fallback(g,text,x,y,size,argb); return; }

        List<Quad> quads=new ArrayList<>(text.length());
        float pen=x-.75f, baseline=y+size*.7f;
        int previous=-1;
        for(int index=0;index<text.length();) {
            int cp=text.codePointAt(index);
            index+=Character.charCount(cp);
            if(cp=='§') { if(index<text.length())index++;continue; }
            Glyph gl=font.glyphs.get(cp);
            if(gl==null) continue;
            if(previous!=-1){
                long key=((long)previous<<32)|(cp&0xffffffffL);
                pen+=font.kernings.getOrDefault(key,0f)*size;
            }
            if(gl.ink) {
                // Same top-origin conversion as Zenith 1.21.8 MsdfGlyph.java
                float x0=pen, x1=pen+(gl.planeRight-gl.planeLeft)*size;
                float y0=baseline-gl.planeTop*size;
                float y1=y0+(gl.planeTop-gl.planeBottom)*size;
                quads.add(new Quad(x0,y0,x1,y1,
                    gl.atlasLeft/font.width,1f-gl.atlasTop/font.height,
                    gl.atlasRight/font.width,1f-gl.atlasBottom/font.height));
            }
            pen+=gl.advance*size + .05f*size;
            previous=cp;
        }
        if(quads.isEmpty())return;
        Matrix3x2fc pose=new Matrix3x2f(g.pose());
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE;
        for(Quad q:quads) {
            minX=Math.min(minX,(int)Math.floor(q.x0)); minY=Math.min(minY,(int)Math.floor(q.y0));
            maxX=Math.max(maxX,(int)Math.ceil(q.x1)); maxY=Math.max(maxY,(int)Math.ceil(q.y1));
        }
        ScreenRectangle bounds=new ScreenRectangle(minX,minY,Math.max(1,maxX-minX+1),Math.max(1,maxY-minY+1))
            .transformMaxBounds(pose);
        GpuSampler sampler=RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        ((GuiGraphicsExtractorAccessor)g).zenithmusic$getGuiRenderState()
            .addGuiElement(new TextElement(pose,List.copyOf(quads),argb,texture.getTextureView(),sampler,bounds));
    }

    private record TextElement(Matrix3x2fc pose,List<Quad> quads,int color,
                               GpuTextureView view,GpuSampler sampler,ScreenRectangle bounds)
             implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }
        @Override public TextureSetup textureSetup() { return TextureSetup.singleTexture(view,sampler); }
        @Override public ScreenRectangle scissorArea() { return null; }
        @Override public void buildVertices(VertexConsumer out) {
            for(Quad q:quads) {
                out.addVertexWith2DPose(pose,q.x0,q.y0).setUv(q.u0,q.v0).setColor(color);
                out.addVertexWith2DPose(pose,q.x0,q.y1).setUv(q.u0,q.v1).setColor(color);
                out.addVertexWith2DPose(pose,q.x1,q.y1).setUv(q.u1,q.v1).setColor(color);
                out.addVertexWith2DPose(pose,q.x1,q.y0).setUv(q.u1,q.v0).setColor(color);
            }
        }
    }
}
