// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.settings;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Optional video UI integrations. Implementations retain ownership of validation,
 * draft values, persistence and renderer notifications. Called on the client thread,
 * except Provider.prepareText, which must only read resources on a reload worker.
 */
public final class VideoSettingsProviders {
    public enum Kind { BOOLEAN, SLIDER, CHOICE, EXTERNAL }
    public interface Option {
        String id();
        Component name();
        Component tooltip();
        Component valueText();
        Kind kind();
        boolean available();
        boolean changed();
        void step(int direction);
        default boolean checked(){return false;}
        default double fraction(){return 0;}
        default void fraction(double value){}
        /** Discard this option's draft. This is NOT a factory reset. */
        void discard();
    }
    public record Group(String id,List<Option> options) {
        public Group { options=List.copyOf(options); }
    }
    public record Page(String id,Component name,List<Group> groups) {
        public Page { groups=List.copyOf(groups); }
    }
    public record License(Component name,Component description,String text) {}
    public record Apply(boolean success,Component message) {}
    public interface Session {
        Component name();
        List<Page> pages();
        Set<String> coveredVanillaTranslationKeys();
        boolean changed();
        Apply apply();
        void discard();
        /** Original upstream UI, using this same model; it may apply separately. */
        Screen originalScreen(Screen returnTo);
    }
    public interface Provider {
        String id();
        Component name();
        boolean matches(Screen incoming);
        Screen parent(Screen incoming);
        Session capture(Screen incoming);
        Session create(Screen parent);
        List<License> licenses();
        default String prepareText(ResourceManager resources,String language){return "";}
    }
    private static final List<Provider> PROVIDERS=new CopyOnWriteArrayList<>();
    public static void register(Provider provider){
        Objects.requireNonNull(provider);
        if(PROVIDERS.stream().anyMatch(p->p.id().equals(provider.id())))
            throw new IllegalStateException("Duplicate video provider: "+provider.id());
        PROVIDERS.add(provider);
    }
    public static List<Provider> providers(){return List.copyOf(PROVIDERS);}
    public static Optional<Provider> matching(Screen screen){
        return screen==null?Optional.empty():PROVIDERS.stream().filter(p->p.matches(screen)).findFirst();
    }
    private VideoSettingsProviders(){}
}
