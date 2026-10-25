// SPDX-License-Identifier: MIT
package priv.seventeen.artist.aperture.api.render.terrain;

/** Version 1 terrain shading contract. Programs remain owned by the caller. Render-thread only. */
public final class TerrainShaderApi {
    public interface Backend {
        String fragmentLibrary();
        void beforePass(boolean translucent);
        void bind(int program,boolean translucent);
        void unbind();
        void forget(int program);
        void failure(String reason,Exception cause);
    }
    public interface Connection {
        boolean ready();
        java.util.Map<String,Object> diagnostics();
    }
    private static volatile Backend backend;
    private static volatile Connection connection;
    public static void installConnection(Connection value){connection=java.util.Objects.requireNonNull(value);}
    public static boolean connectionReady(){var c=connection;return c!=null&&c.ready();}
    public static java.util.Map<String,Object> connectionStatus(){var c=connection;return c==null?java.util.Map.of("connected",false):c.diagnostics();}
    public static void installBackend(Backend value){backend=java.util.Objects.requireNonNull(value);}
    public static boolean available(){return backend!=null;}
    public static String fragmentLibrary(){return require().fragmentLibrary();}
    public static void beforePass(boolean translucent){require().beforePass(translucent);}
    public static void bind(int program,boolean translucent){require().bind(program,translucent);}
    public static void unbind(){var b=backend;if(b!=null)b.unbind();}
    public static void forget(int program){var b=backend;if(b!=null)b.forget(program);}
    public static void failure(String reason,Exception cause){var b=backend;if(b!=null)b.failure(reason,cause);}
    private static Backend require(){var b=backend;if(b==null)throw new IllegalStateException("Terrain shader service is not installed");return b;}
    private TerrainShaderApi(){}
}
