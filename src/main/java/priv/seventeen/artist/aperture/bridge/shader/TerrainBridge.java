// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.shader;

import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;
import net.minecraft.resources.ResourceLocation;
import org.embeddedt.embeddium.render.ShaderModBridge;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainShaderApi;
import priv.seventeen.artist.aperture.bridge.material.MaterialScope;

/** Bootstrap entry; actual hook certification is performed before the AP compatibility gate opens. */
public final class TerrainBridge {
    private static volatile boolean installed,certified,failed;
    private static volatile String reason="not_installed";
    private static volatile long sourcePatchCount,programBindCount;
    public static void sourcePatched(){sourcePatchCount++;}
    public static void programBound(){programBindCount++;}
    public static void install(){
        installed=true;certified=false;failed=false;
        try{
            for(String extension:new String[]{"vsh","fsh"}){
                String source= ShaderLoader.getShaderSource(
                    new ResourceLocation("sodium","blocks/block_layer_opaque."+extension));
                TerrainSourceAdapter.certify(source,extension.equals("vsh"));
            }
            certified=true;reason="ready_for_first_compile";
        }catch(Exception error){reason="source_contract: "+error.getMessage();}
        TerrainShaderApi.installConnection(new TerrainShaderApi.Connection(){
            public boolean ready(){return TerrainBridge.ready();}
            public java.util.Map<String,Object> diagnostics(){return java.util.Map.of(
                "connected",installed,"ready",ready(),"sourceCertified",certified,
                "compact",compact(),"failed",failed,"reason",reason,
                "managedVertices", MaterialScope.managedVertices(),
                "foreignVertices",MaterialScope.foreignVertices(),
                "sourcePatchCount",sourcePatchCount,"programBindCount",programBindCount);}
        });
    }
    public static boolean compact(){return !SodiumClientMod.canUseVanillaVertices()
        &&!ShaderModBridge.emulateLegacyColorBrightnessFormat();}
    /** Keep decoding previously tagged meshes after an optics compilation failure. */
    public static boolean installed(){return installed&&certified&&compact()&&TerrainShaderApi.available();}
    public static boolean ready(){return installed()&&!failed;}
    public static void failure(Exception error){
        failed=true;reason="terrain_shader_failed: "+error.getMessage();
        TerrainShaderApi.failure(reason,error);
    }
    private TerrainBridge(){}
}
