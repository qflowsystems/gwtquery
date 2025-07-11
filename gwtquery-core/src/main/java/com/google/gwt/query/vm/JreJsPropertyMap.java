package com.google.gwt.query.vm;

import jsinterop.base.JsPropertyMap;
import elemental2.core.JsObject;
import java.util.HashMap;
import java.util.Map;

public class JreJsPropertyMap implements JsPropertyMap<Object> {
    private final Map<String, Object> map = new HashMap<>();

    @Override
    public Object get(String key) {
        return map.get(key);
    }

    @Override
    public void set(String key, Object value) {
        map.put(key, value);
    }

    @Override
    public boolean has(String key) {
        return map.containsKey(key);
    }

    @Override
    public void delete(String key) {
        map.remove(key);
    }

    @Override
    public String toString() {
        return map.toString();
    }

    // Utility for tests that need a JsObject
    public JsObject asJsObject() {
        // Not a real JsObject, but enough for JVM-side tests
        return null;
    }
} 