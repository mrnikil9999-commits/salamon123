package zenith.zov.music.graphics;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostChainConfig;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.UniformValue;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Zenith's ORIGINAL eight-sample Kawase shader kernels, migrated to the 26.3
 * post-processing render graph. Four actual GPU passes:
 *   main -> 1/2 -> 1/4 -> 1/2 -> full-resolution persistent blurred texture.
 *
 * The game framebuffer is only READ, never overwritten. The caller composites
 * the resulting texture through Zenith's original SDF/squircle mask.
 *
 * Runtime-unavailable fields or GPU compilation errors are caught and disable
 * only the optional blur, never the entire Fabric client. No third-party ASM,
 * GL calls or shaders from untrusted resource packs are required.
 */
public final class ZenithKawase {
    private static final Identifier PREFIX =
        Identifier.fromNamespaceAndPath("zenithmusic", "kawase");
    private static final Identifier SMALL_A =
        Identifier.fromNamespaceAndPath("zenithmusic", "kawase_half");
    private static final Identifier SMALL_B =
        Identifier.fromNamespaceAndPath("zenithmusic", "kawase_quarter");
    private static final Identifier OUTPUT =
        Identifier.fromNamespaceAndPath("zenithmusic", "kawase_result");

    private static final Identifier DOWN =
        Identifier.fromNamespaceAndPath("zenithmusic", "post/kawase_down");
    private static final Identifier UP =
        Identifier.fromNamespaceAndPath("zenithmusic", "post/kawase_up");
    private static final Identifier SCREENQUAD =
        Identifier.withDefaultNamespace("core/screenquad");

    private static final CrossFrameResourcePool POOL = new CrossFrameResourcePool(3);
    private static PostChain chain;
    private static int lastW=-1, lastH=-1;
    private static long lastCaptureNano=0;
    private static GpuTextureView lastView;
    private static boolean unsupported;
    private static boolean warned;

    private ZenithKawase() {}

    /**
     * Called on the graphics thread during GUI extraction. Multiple elements
     * drawn in the same frame reuse one capture instead of reprocessing.
     */
    public static GpuTextureView capture(Minecraft mc) {
        if (unsupported || !mc.isGameLoadFinished()) return null;
        try {
            RenderTarget main=mc.gameRenderer.mainRenderTarget();
            if (main == null || main.width<4 || main.height<4) return null;
            int w=main.width,h=main.height;
            if (chain == null || w!=lastW || h!=lastH) {
                if (chain != null) chain.close();
                chain=load(mc,w,h);
                lastW=w;
                lastH=h;
                lastView=null;
                lastCaptureNano=0;
            }
            // Avoid a second post chain when the compact island and expanded
            // music card are extracted sequentially in the same GUI frame.
            long now=System.nanoTime();
            if (lastView != null && now-lastCaptureNano < TimeUnit.MILLISECONDS.toNanos(4)) {
                return lastView;
            }
            chain.process(main,POOL);
            POOL.endFrame();
            lastCaptureNano=now;
            RenderTarget out=targets(chain).get(OUTPUT);
            lastView=out == null ? null : out.getColorTextureView();
            return lastView;
        } catch (Throwable problem) {
            unsupported=true;
            if(!warned){
                warned=true;
                System.err.println("[ZenithMusic] Kawase post-processing could not start; " +
                    "music remains functional without blur: "+problem);
                problem.printStackTrace(System.err);
            }
            return null;
        }
    }

    private static PostChain load(Minecraft mc,int width,int height) throws Exception {
        int halfW=Math.max(2,width/2),halfH=Math.max(2,height/2);
        int quarterW=Math.max(2,width/4),quarterH=Math.max(2,height/4);
        PostChainConfig.InternalTarget half=
            new PostChainConfig.InternalTarget(Optional.of(halfW),Optional.of(halfH),false,0);
        PostChainConfig.InternalTarget quarter=
            new PostChainConfig.InternalTarget(Optional.of(quarterW),Optional.of(quarterH),false,0);
        PostChainConfig.InternalTarget fullPersistent=
            new PostChainConfig.InternalTarget(Optional.empty(),Optional.empty(),true,0);

        List<PostChainConfig.Pass> stages=new ArrayList<>(4);
        stages.add(pass(DOWN,PostChain.MAIN_TARGET_ID,SMALL_A,1.25f));
        stages.add(pass(DOWN,SMALL_A,SMALL_B,1.75f));
        stages.add(pass(UP,SMALL_B,SMALL_A,1.75f));
        stages.add(pass(UP,SMALL_A,OUTPUT,1.25f));
        var config=new PostChainConfig(
            Map.of(SMALL_A,half,SMALL_B,quarter,OUTPUT,fullPersistent),
            List.copyOf(stages)
        );
        ShaderManager manager=mc.getShaderManager();
        Projection projection=(Projection)privateField(manager,"postChainProjection");
        ProjectionMatrixBuffer buffer=(ProjectionMatrixBuffer)privateField(manager,"postChainProjectionMatrixBuffer");
        return PostChain.load(config,mc.getTextureManager(),
             LevelTargetBundle.MAIN_TARGETS,PREFIX,projection,buffer);
    }

    private static PostChainConfig.Pass pass(Identifier shader,Identifier input,Identifier output,float offset) {
        return new PostChainConfig.Pass(
            SCREENQUAD,shader,
            List.of(new PostChainConfig.TargetInput("In",input,false,true)),
            output,
            Map.of("ZenithKawaseConfig",List.of(new UniformValue.FloatUniform(offset)))
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<Identifier,RenderTarget> targets(PostChain chain) throws ReflectiveOperationException {
        return (Map<Identifier,RenderTarget>)privateField(chain,"persistentTargets");
    }

    private static Object privateField(Object owner,String name) throws ReflectiveOperationException {
        Field field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }
}
