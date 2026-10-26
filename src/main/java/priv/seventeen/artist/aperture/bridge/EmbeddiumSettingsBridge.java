// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge;

import java.io.IOException;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.ModList;
import org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen;
import priv.seventeen.artist.aperture.api.settings.VideoSettingsProviders;

/**
 * Independently replaceable integration for Embeddium 0.3.31.
 * Upstream owns the option model and apply/reload implementation; this adapter
 * exports that model through Aperture's MIT UI API, without copying the UI.
 */
@SuppressWarnings("removal")
public final class EmbeddiumSettingsBridge implements VideoSettingsProviders.Provider {
    private static final String SOURCE_REPOSITORY="https://github.com/17Artist/aperture-embeddium-bridge";
    private final Set<Screen> originalScreens=Collections.newSetFromMap(new WeakHashMap<>());
    private final String version=ModList.get().getModContainerById("embeddium")
            .map(c->c.getModInfo().getVersion().toString()).orElse("unknown");
    private final List<VideoSettingsProviders.License> licenses=List.of(
            license("Embeddium / Aperture Embeddium Bridge · LGPL 3.0","/META-INF/licenses/Embeddium-LGPL-3.0.txt"),
            license("GNU GPL 3.0","/META-INF/licenses/Embeddium-GPL-3.0.txt"));

    /** Call once on the client, before the initial resource reload. */
    public static void install(){VideoSettingsProviders.register(new EmbeddiumSettingsBridge());}
    @Override public String id(){return "aperture_embeddium_bridge";}
    @Override public Component name(){return Component.literal("Embeddium "+version);}
    @Override public boolean matches(Screen incoming){
        return !originalScreens.contains(incoming)
                &&(incoming instanceof SodiumOptionsGUI||incoming instanceof EmbeddiumVideoOptionsScreen);
    }
    @Override public Screen parent(Screen incoming){return (Screen)read(incoming,"prevScreen");}
    @Override public VideoSettingsProviders.Session capture(Screen incoming){return new Session(incoming);}
    @Override public VideoSettingsProviders.Session create(Screen parent){return capture(new SodiumOptionsGUI(parent));}
    @Override public List<VideoSettingsProviders.License> licenses(){return licenses;}

    private VideoSettingsProviders.License license(String title,String path){
        String body;
        try(var stream=EmbeddiumSettingsBridge.class.getResourceAsStream(path)){
            if(stream==null)throw new IOException("Missing "+path);
            body=new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }catch(IOException error){throw new IllegalStateException("Bridge license resource missing",error);}
        return new VideoSettingsProviders.License(Component.literal(title),
                Component.literal("Aperture Embeddium Bridge — Copyright (C) 2026 17Artist\n")
                        .append(Component.translatable("aperture.bridge.license",version))
                        .append("\n").append(Component.translatable("aperture.bridge.source",SOURCE_REPOSITORY))
                        .append("\nhttps://github.com/FiniteReality/embeddium\nhttps://github.com/CaffeineMC/sodium"),
                "Aperture Embeddium Bridge — Copyright (C) 2026 17Artist\n"
                        +"Embeddium: embeddedt. Sodium: JellySquid and the CaffeineMC team.\n"
                        +"Forge port: Asek3. Upstream credits and component notices are retained in the separate Embeddium binary and source.\n"
                        +"Aperture Embeddium Bridge source and build instructions: "+SOURCE_REPOSITORY+"\n\n"+body);
    }
    /** Read translations off-thread, without constructing options, screens or GL objects. */
    @Override public String prepareText(ResourceManager resources,String language){
        StringBuilder text=new StringBuilder();
        for(String code:new LinkedHashSet<>(List.of("en_us",language))){
            for(String namespace:List.of("sodium","embeddium","aperture_embeddium_bridge","minecraft")){
                for(var resource:resources.getResourceStack(new ResourceLocation(namespace,"lang/"+code+".json"))){
                    try(var reader=resource.openAsReader()){
                        for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                            String key=entry.getKey();
                            if(!namespace.equals("minecraft")||key.startsWith("options.")||key.startsWith("gui.")||key.equals("stat.generalButton"))
                                if(entry.getValue().isJsonPrimitive())text.append(entry.getValue().getAsString());
                        }
                    }catch(Exception failure){LogUtils.getLogger().warn("Cannot warm provider language {}/{}",namespace,code,failure);}
                }
            }
        }
        for(var license:licenses)text.append(license.text());
        return text.toString();
    }

    private final class Session implements VideoSettingsProviders.Session {
        private final Screen owner;
        private final List<OptionPage> sourcePages;
        private final List<VideoSettingsProviders.Page> pages;
        private final Set<String> nativeKeys;
        // Upstream commits values before saving. A partial failure cannot safely
        // be replayed as though none of its renderer notifications had happened.
        private boolean failed;
        @SuppressWarnings("unchecked") Session(Screen owner){
            this.owner=owner;
            sourcePages=List.copyOf((List<OptionPage>)read(owner,"pages"));
            List<VideoSettingsProviders.Page> result=new ArrayList<>();
            Set<String> covered=new HashSet<>();
            int p=0;
            for(var page:sourcePages){
                List<VideoSettingsProviders.Group> groups=new ArrayList<>();int g=0;
                for(var group:page.getGroups()){
                    List<VideoSettingsProviders.Option> options=new ArrayList<>();int o=0;
                    for(var option:group.getOptions()){
                        if(option.getName().getContents() instanceof TranslatableContents translatable)
                            covered.add(translatable.getKey());
                        options.add(new AdaptedOption(option,"page"+p+"/group"+g+"/option"+o++));
                    }
                    groups.add(new VideoSettingsProviders.Group(String.valueOf(group.getId()),options));g++;
                }
                result.add(new VideoSettingsProviders.Page(String.valueOf(page.getId()),page.getName(),groups));p++;
            }
            pages=List.copyOf(result);
            // Different captions for the same vanilla setting must not create a
            // second immediate editor beside the upstream draft.
            covered.addAll(Set.of("options.fullscreen.resolution","options.biomeBlendRadius","options.renderClouds",
                    "options.ao","options.entityDistanceScaling"));
            nativeKeys=Set.copyOf(covered);
            // Verify the private entrypoint before taking over the incoming UI.
            method(owner.getClass(),"applyChanges");
        }
        private Stream<Option<?>> options(){return sourcePages.stream().flatMap(page->page.getOptions().stream());}
        @Override public Component name(){return EmbeddiumSettingsBridge.this.name();}
        @Override public List<VideoSettingsProviders.Page> pages(){return pages;}
        @Override public Set<String> coveredVanillaTranslationKeys(){return nativeKeys;}
        @Override public boolean changed(){return failed||options().anyMatch(Option::hasChanged);}
        @Override public VideoSettingsProviders.Apply apply(){
            if(failed)return new VideoSettingsProviders.Apply(false,Component.translatable("aperture.bridge.apply_failed"));
            boolean restart=options().anyMatch(o->o.hasChanged()&&o.getFlags().contains(OptionFlag.REQUIRES_GAME_RESTART));
            try{
                // Reuse upstream's bindings, renderer notifications and persistence.
                method(owner.getClass(),"applyChanges").invoke(owner);
                return new VideoSettingsProviders.Apply(true,Component.translatable(restart?"aperture.bridge.applied_restart":"aperture.bridge.applied"));
            }catch(ReflectiveOperationException|RuntimeException error){
                failed=true;
                LogUtils.getLogger().error("Embeddium settings apply failed; partial upstream changes may already be effective",error);
                return new VideoSettingsProviders.Apply(false,Component.translatable("aperture.bridge.apply_failed"));
            }
        }
        @Override public void discard(){options().forEach(Option::reset);}
        @Override public Screen originalScreen(Screen returnTo){
            var screen=new EmbeddiumVideoOptionsScreen(returnTo,sourcePages);
            originalScreens.add(screen);
            return screen;
        }
    }

    private static final class AdaptedOption implements VideoSettingsProviders.Option {
        private final Option<?> source;
        private final String id;
        private final VideoSettingsProviders.Kind kind;
        private int min,max,interval;
        private ControlValueFormatter formatter;
        private Object[] choices;
        private Component[] names;
        AdaptedOption(Option<?> source,String fallbackId){
            this.source=source;id=source.getId()==null?fallbackId:source.getId().toString();
            var control=source.getControl();
            if(control instanceof SliderControl){
                kind=VideoSettingsProviders.Kind.SLIDER;
                min=(Integer)read(control,"min");max=(Integer)read(control,"max");interval=(Integer)read(control,"interval");
                formatter=(ControlValueFormatter)read(control,"mode");
                if(max<=min||interval<=0)throw new IllegalStateException("Invalid upstream slider "+id);
            }else if(control instanceof TickBoxControl)kind=VideoSettingsProviders.Kind.BOOLEAN;
            else if(control instanceof CyclingControl<?> cycle){
                kind=VideoSettingsProviders.Kind.CHOICE;
                choices=((Object[])read(control,"allowedValues")).clone();names=cycle.getNames().clone();
                if(choices.length==0)throw new IllegalStateException("Empty upstream choices "+id);
            }else kind=VideoSettingsProviders.Kind.EXTERNAL;
        }
        @Override public String id(){return id;}
        @Override public Component name(){return source.getName();}
        @Override public Component tooltip(){
            var text=source.getTooltip().copy();
            if(source.getImpact()!=null)text.append("\n").append(Component.translatable("aperture.bridge.impact",source.getImpact().getLocalizedName()));
            if(source.getFlags().contains(OptionFlag.REQUIRES_GAME_RESTART))text.append("\n").append(Component.translatable("aperture.bridge.restart"));
            return text;
        }
        @Override public VideoSettingsProviders.Kind kind(){return kind;}
        @Override public boolean available(){return source.isAvailable();}
        @Override public boolean changed(){return source.hasChanged();}
        @Override public boolean checked(){return Boolean.TRUE.equals(source.getValue());}
        @Override public Component valueText(){
            Object current=source.getValue();
            if(kind==VideoSettingsProviders.Kind.BOOLEAN)return Component.translatable(checked()?"options.on":"options.off");
            if(kind==VideoSettingsProviders.Kind.SLIDER){
                int value=((Number)current).intValue();
                if(id.endsWith(":chunk_update_threads"))return Component.translatable(value==0?"aperture.bridge.threads_auto":"aperture.bridge.threads",value);
                return formatter.format(value);
            }
            if(kind==VideoSettingsProviders.Kind.CHOICE&&current instanceof Enum<?> value&&value.ordinal()<names.length)return names[value.ordinal()];
            return Component.literal(String.valueOf(current));
        }
        @Override public void step(int direction){
            if(!available())return;
            if(kind==VideoSettingsProviders.Kind.BOOLEAN)set(source,!checked());
            else if(kind==VideoSettingsProviders.Kind.SLIDER)number(((Number)source.getValue()).intValue()+(long)Integer.signum(direction)*interval);
            else if(kind==VideoSettingsProviders.Kind.CHOICE){
                int at=Arrays.asList(choices).indexOf(source.getValue());
                set(source,choices[Math.floorMod(at+Integer.signum(direction),choices.length)]);
            }
        }
        private void number(double value){set(source,(int)Math.max(min,Math.min(max,min+Math.round((value-min)/interval)*(long)interval)));}
        @Override public double fraction(){return (((Number)source.getValue()).doubleValue()-min)/(max-min);}
        @Override public void fraction(double value){if(available())number(min+Math.max(0,Math.min(1,value))*(max-min));}
        @Override public void discard(){source.reset();}
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private static void set(Option option,Object value){option.setValue(value);}
    private static Object read(Object target,String name){
        for(Class<?> type=target.getClass();type!=null;type=type.getSuperclass()){
            try{var field=type.getDeclaredField(name);field.setAccessible(true);return field.get(target);}
            catch(NoSuchFieldException ignored){}
            catch(ReflectiveOperationException error){throw new IllegalStateException("Cannot read upstream "+name,error);}
        }
        throw new IllegalStateException("Unsupported upstream field "+name);
    }
    private static Method method(Class<?> type,String name){
        for(Class<?> current=type;current!=null;current=current.getSuperclass()){
            try{var method=current.getDeclaredMethod(name);method.setAccessible(true);return method;}
            catch(NoSuchMethodException ignored){}
        }
        throw new IllegalStateException("Unsupported upstream method "+name);
    }
}
