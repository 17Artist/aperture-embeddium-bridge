// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.shader;

import net.minecraft.resources.ResourceLocation;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainShaderApi;

/**
 * Source hooks for the certified terrain ABI. Upstream source stays upstream: preserve its decode,
 * translations, fog and pass specialization, append original bridge glue plus AP-owned algorithms.
 */
public final class TerrainSourceAdapter {
    public static String adapt(ResourceLocation name,String source){
        if(!TerrainBridge.installed()||!name.getNamespace().equals("sodium"))return source;
        String adapted=switch(name.getPath()){
            case "blocks/block_layer_opaque.vsh"->vertex(source);
            case "blocks/block_layer_opaque.fsh"->TerrainBridge.ready()?fragment(source):source;
            default->source;
        };
        if(!adapted.equals(source))TerrainBridge.sourcePatched();
        return adapted;
    }
    public static void certify(String source,boolean vertex){
        replace(source,"void main() {","void main() {");
        if(vertex){
            replace(source,"_vert_init();","_vert_init();");
            replace(source,"vec3 position = _vert_position + translation;","vec3 position = _vert_position + translation;");
            replace(source,"v_Color = _vert_color * _sample_lightmap(u_LightTex, _vert_tex_light_coord);",
                "v_Color = _vert_color * _sample_lightmap(u_LightTex, _vert_tex_light_coord);");
        }
    }
    private static String replace(String source,String anchor,String replacement){
        if(source.indexOf(anchor)<0||source.indexOf(anchor)!=source.lastIndexOf(anchor))
            throw new IllegalStateException("Unsupported terrain shader source: "+anchor);
        return source.replace(anchor,replacement);
    }
    private static String vertex(String source){
        String declarations= TerrainMotionApi.vertexLibrary()+"\n"+"""
            out vec3 apTerrainRelative;
            out vec4 apTerrainTint;
            out vec2 apTerrainLight;
            out vec3 apTerrainBlockShare;
            flat out int apTerrainFlags;
            """;
        source=replace(source,"void main() {",declarations+"\nvoid main() {");
        source=replace(source,"_vert_init();","""
            _vert_init();
            #ifndef USE_VERTEX_COMPRESSION
            #error Aperture bridge requires certified compact terrain vertices
            #endif
            ivec2 apTaggedLight=_vert_tex_light_coord;
            _vert_tex_light_coord&=ivec2(255);
            int apAmbient=(apTaggedLight.x>>8)&255;
            apTerrainFlags=apAmbient>0?((apTaggedLight.y>>8)&255):0;
            apTerrainLight=clamp(vec2(_vert_tex_light_coord)/240.0,0.0,1.0);
            apTerrainTint=apAmbient>0?vec4(_vert_color.rgb*mix(1.0,float(apAmbient)/255.0,.55),1.0):_vert_color;
            // Match the certified host's integer colorByte * brightnessByte >> 8.
            if(apAmbient>0)_vert_color=vec4(floor(round(_vert_color.rgb*255.0)*round(_vert_color.a*255.0)/256.0)/255.0,1.0);
            """);
        source=replace(source,"vec3 position = _vert_position + translation;",
            "vec3 position = apFoliage(_vert_position + translation,apTerrainFlags);\napTerrainRelative=position;");
        source=replace(source,"v_Color = _vert_color * _sample_lightmap(u_LightTex, _vert_tex_light_coord);","""
            v_Color = _vert_color * _sample_lightmap(u_LightTex, _vert_tex_light_coord);
            vec3 apCombined=_sample_lightmap(u_LightTex,_vert_tex_light_coord).rgb;
            vec3 apSky=_sample_lightmap(u_LightTex,ivec2(0,_vert_tex_light_coord.y)).rgb;
            apTerrainBlockShare=clamp((apCombined-apSky)/max(apCombined,vec3(.0001)),0.0,1.0);
            """);
        return source;
    }
    private static String fragment(String source){
        source=replace(source,"void main() {","void apHostTerrainMain() {");
        String library=TerrainShaderApi.fragmentLibrary()
            .replace("apTerrainModelView","u_ModelViewMatrix").replace("apTerrainProjection","u_ProjectionMatrix");
        return source+"\n"+library+"""
            
            in vec3 apTerrainRelative;
            in vec4 apTerrainTint;
            in vec2 apTerrainLight;
            in vec3 apTerrainBlockShare;
            flat in int apTerrainFlags;
            layout(location=1) out vec4 apTerrainMetadata;
            layout(location=2) out vec4 apTerrainMaterial;
            void main(){
                vec4 texel=texture(u_BlockTex,v_TexCoord,v_MaterialMipBias);
                if(apTerrainEnhanced==0){
                    #ifdef USE_FRAGMENT_DISCARD
                    if(texel.a<v_MaterialAlphaCutoff)discard;
                    #endif
                }
                PackSurface surface=apTerrainShade(texel,apTerrainTint,v_Color,v_TexCoord,apTerrainLight,
                    apTerrainRelative,apTerrainBlockShare,apTerrainFlags,u_FogColor.rgb);
                fragColor=apTerrainEnhanced!=0?surface.color:
                    _linearFog(surface.color,v_FragDistance,u_FogColor,u_FogStart,u_FogEnd);
                apTerrainMetadata=surface.metadata;
                apTerrainMaterial=surface.material;
            }
            """;
    }
    private TerrainSourceAdapter(){}
}
