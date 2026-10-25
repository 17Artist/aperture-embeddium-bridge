// SPDX-License-Identifier: MIT
package priv.seventeen.artist.aperture.api.render.terrain;

/** Optional world-space terrain deformation. The caller owns the current GL program. */
public final class TerrainMotionApi {
    public interface Backend {
        String vertexLibrary();
        void bind(int program,double originX,double originY,double originZ);
        void forget(int program);
    }
    private static volatile Backend backend;
    public static void install(Backend value){backend=java.util.Objects.requireNonNull(value);}
    public static String vertexLibrary(){var b=backend;return b==null?"vec3 apFoliage(vec3 p,int flags){return p;}":b.vertexLibrary();}
    public static void bind(int program,double x,double y,double z){var b=backend;if(b!=null)b.bind(program,x,y,z);}
    public static void forget(int program){var b=backend;if(b!=null)b.forget(program);}
    /** 8=leaves, 9=lower grass tip, 11=upper grass tip. Roots stay fixed; tall joints share weight. */
    public static int vertexFlags(int flags,float y,float minY,float maxY){
        if(flags!=9&&flags!=11)return flags;
        if(maxY-minY<.001f)return flags;
        return y<=minY+.001f?(flags==11?9:0):flags;
    }
    private TerrainMotionApi(){}
}
