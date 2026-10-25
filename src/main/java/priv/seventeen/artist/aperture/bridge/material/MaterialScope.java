// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.material;

import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainMaterialApi;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi;

import java.util.concurrent.atomic.LongAdder;

/** Worker-local, exception-safe scope around known native mesh producers. Never touches foreign quads. */
public final class MaterialScope implements AutoCloseable {
    private static final ThreadLocal<MaterialScope> CURRENT=new ThreadLocal<>();
    private static final LongAdder MANAGED=new LongAdder();
    private static final LongAdder FOREIGN=new LongAdder();
    public static long managedVertices(){return MANAGED.sum();}
    public static long foreignVertices(){return FOREIGN.sum();}
    private final MaterialScope previous;
    public final int flags;
    public final boolean fluid;
    public boolean managed;
    public boolean tintSupported=true;
    public float shade;
    private MaterialScope(int flags,float shade,boolean fluid){
        this.previous=CURRENT.get();this.flags=flags;this.shade=Math.max(.01f,shade);this.fluid=fluid;this.managed=!fluid;
        CURRENT.set(this);
    }
    public static MaterialScope open(int flags,float shade,boolean fluid){return new MaterialScope(flags,shade,fluid);}
    public static MaterialScope current(){return CURRENT.get();}
    public static int rawColor(int original,float brightness){
        return (original&0xffffff)|(Math.max(0,Math.min(255,(int)(brightness*255)))<<24);
    }
    public static void encode(ChunkVertexEncoder.Vertex[] vertices){
        MaterialScope scope=CURRENT.get();
        if(scope==null||!scope.managed){FOREIGN.add(vertices.length);return;}
        MANAGED.add(vertices.length);
        float minY=Float.POSITIVE_INFINITY,maxY=Float.NEGATIVE_INFINITY;
        if(scope.flags==9||scope.flags==11)for(var v:vertices){minY=Math.min(minY,v.y);maxY=Math.max(maxY,v.y);}
        for(var vertex:vertices){
            int ambient=Math.max(1,Math.min(255,Math.round((vertex.color>>>24)/scope.shade)));
            vertex.light=TerrainMaterialApi.encodeLight(vertex.light,ambient, TerrainMotionApi.vertexFlags(scope.flags,vertex.y,minY,maxY));
        }
    }
    @Override public void close(){if(previous==null)CURRENT.remove();else CURRENT.set(previous);}
}
