package com.aniruddho_roy.delete.delete.Screen;

import java.util.HashMap;
import java.util.Map;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.Preferences;
import java.util.prefs.PreferencesFactory;

/** In-memory preferences for the test JVM, including the desktop app's login token. */
public final class TestPreferences extends AbstractPreferences {
    public static final class Factory implements PreferencesFactory {
        private final Preferences user = new TestPreferences();
        private final Preferences system = new TestPreferences();
        public Preferences userRoot() { return user; }
        public Preferences systemRoot() { return system; }
    }

    private final Map<String, String> values = new HashMap<>();
    private final Map<String, TestPreferences> children = new HashMap<>();

    public TestPreferences() { super(null, ""); }
    private TestPreferences(TestPreferences parent, String name) { super(parent, name); }

    protected String getSpi(String key) { return values.get(key); }
    protected void putSpi(String key, String value) { values.put(key, value); }
    protected void removeSpi(String key) { values.remove(key); }
    protected String[] keysSpi() { return values.keySet().toArray(String[]::new); }
    protected String[] childrenNamesSpi() { return children.keySet().toArray(String[]::new); }
    protected AbstractPreferences childSpi(String name) {
        return children.computeIfAbsent(name, n -> new TestPreferences(this, n));
    }
    protected void removeNodeSpi() { ((TestPreferences) parent()).children.remove(name()); }
    protected void syncSpi() {}
    protected void flushSpi() {}
}
