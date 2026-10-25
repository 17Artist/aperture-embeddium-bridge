// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.shader;
import java.util.ArrayList;
import org.lwjgl.opengl.GL20C;
/** Error-path ownership only. Successful programs retain the upstream lifetime. */
public final class CompileScope implements AutoCloseable {
    private static final ThreadLocal<CompileScope> CURRENT=new ThreadLocal<>();
    private final ArrayList<Integer> shaders=new ArrayList<>(),programs=new ArrayList<>();
    private final CompileScope previous=CURRENT.get();
    private boolean committed;
    public CompileScope(){CURRENT.set(this);}
    public static int shader(int id){var scope=CURRENT.get();if(scope!=null)scope.shaders.add(id);return id;}
    public static int program(int id){var scope=CURRENT.get();if(scope!=null)scope.programs.add(id);return id;}
    public void commit(){committed=true;}
    public void close(){
        if(previous==null)CURRENT.remove();else CURRENT.set(previous);
        if(!committed){
            for(int id:programs)if(GL20C.glIsProgram(id))GL20C.glDeleteProgram(id);
            for(int id:shaders)if(GL20C.glIsShader(id))GL20C.glDeleteShader(id);
        }
    }
}
