/*
 * Copyright 2014, The gwtquery team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package com.google.gwt.query.vm;

import com.google.gwt.query.client.Function;
import com.google.gwt.query.client.IsProperties;
import com.google.gwt.query.client.Properties;
import com.google.gwt.query.client.builders.JsonBuilder;
import com.google.gwt.query.client.builders.Name;
import com.google.gwt.query.rebind.JsonBuilderGenerator;
import com.google.gwt.query.vm.JsonFactoryJre.JreJsonFunction;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

import elemental2.core.JsArray;
import elemental2.core.JsObject;
import elemental2.core.Global;
import jsinterop.base.JsPropertyMap;

/**
 * Reflection handler for JsonBuilder implementation in JVM. 
 */
public class JsonBuilderHandler implements InvocationHandler {

  static JsonFactoryJre jsonFactory = new JsonFactoryJre();

  private JsPropertyMap<Object> jsonObject;

  public JsonBuilderHandler() {
    // Use a JVM-compatible approach instead of JsPropertyMap.of()
    jsonObject = createEmptyJsPropertyMap();
  }

  public JsonBuilderHandler(JsPropertyMap<Object> j) {
    jsonObject = j;
  }

  public JsonBuilderHandler(String payload) throws Throwable {
    // Parse JSON string to JsPropertyMap
    jsonObject = parseJson(payload);
  }

  private JsPropertyMap<Object> createEmptyJsPropertyMap() {
    // Use the JVM-compatible implementation for tests
    return new com.google.gwt.query.vm.JreJsPropertyMap();
  }

  private JsPropertyMap<Object> parseJson(String json) {
    // For JVM, we'll need to implement JSON parsing
    // For now, create an empty object
    return createEmptyJsPropertyMap();
  }

  @SuppressWarnings("unchecked")
  private <T> Object jsonArrayToList(JsArray<Object> j, Class<T> ctype, boolean isArray) {
    if (j == null) {
      return null;
    }
    
    List<T> l = new ArrayList<>();
    for (int i = 0; j != null && i < j.length; i++) {
      l.add((T) getValue(j, i, null, null, ctype, null));
    }
    
    return l.isEmpty() ? Collections.emptyList() : isArray ? l.toArray((T[]) Array.newInstance(ctype, l.size())) : l;
  }

  private Double toDouble(String attr, JsArray<Object> arr, int idx, JsPropertyMap<Object> obj) {
    try {
      Object value = obj != null ? obj.get(attr) : arr.getAt(idx);
      if (value instanceof Number) {
        return ((Number) value).doubleValue();
      }
      return 0d;
    } catch (Exception e) {
      return 0d;
    }
  }

  private Object getValue(JsArray<Object> arr, int idx, JsPropertyMap<Object> obj, String attr, Class<?> clz,
      Method method) {
    if (clz.equals(Boolean.class) || clz == Boolean.TYPE) {
      try {
        Object value = obj != null ? obj.get(attr) : arr.getAt(idx);
        return value instanceof Boolean ? (Boolean) value : Boolean.FALSE;
      } catch (Exception e) {
        return Boolean.FALSE;
      }
    } else if (clz.equals(Date.class)) {
      Object value = obj != null ? obj.get(attr) : arr.getAt(idx);
      if (value instanceof Number) {
        return new Date(((Number) value).longValue());
      }
      return new Date();
    } else if (clz.equals(Byte.class) || clz == Byte.TYPE) {
      return toDouble(attr, arr, idx, obj).byteValue();
    } else if (clz.equals(Short.class) || clz == Short.TYPE) {
      return toDouble(attr, arr, idx, obj).shortValue();
    } else if (clz.equals(Integer.class) || clz == Integer.TYPE) {
      return toDouble(attr, arr, idx, obj).intValue();
    } else if (clz.equals(Double.class) || clz == Double.TYPE) {
      return toDouble(attr, arr, idx, obj);
    } else if (clz.equals(Float.class) || clz == Float.TYPE) {
      return toDouble(attr, arr, idx, obj).floatValue();
    } else if (clz.equals(Long.class) || clz == Long.TYPE) {
      return toDouble(attr, arr, idx, obj).longValue();
    }

    Object ret = obj != null ? obj.get(attr) : arr.getAt(idx);
    if (ret instanceof JreJsonFunction || clz.equals(Function.class)) {
      return ret != null && ret instanceof JreJsonFunction ? ((JreJsonFunction) ret).getFunction()
          : null;
    } else if (ret == null) {
      return null;
    } else if (ret instanceof String) {
      return ret;
    } else if (ret instanceof Boolean) {
      return ret;
    } else if (ret instanceof Number) {
      return toDouble(attr, arr, idx, obj);
    } else if (ret instanceof JsArray || clz.isArray() || clz.equals(List.class)) {
      Class<?> ctype = Object.class;
      if (clz.isArray()) {
        ctype = clz.getComponentType();
      } else {
        Type returnType = method.getGenericReturnType();
        if (returnType instanceof ParameterizedType) {
          ctype = (Class<?>) ((ParameterizedType) returnType).getActualTypeArguments()[0];
        }
      }
      return jsonArrayToList((JsArray<Object>) ret, ctype, clz.isArray());
    } else if (ret instanceof JsPropertyMap) {
      if (clz == Object.class) {
        return jsonFactory.createBinder((JsPropertyMap<Object>) ret);
      } else if (IsProperties.class.isAssignableFrom(clz) && !clz.isAssignableFrom(ret.getClass())) {
        return jsonFactory.create(clz, (JsPropertyMap<Object>) ret);
      }
    }
    return ret;
  }

  private <T> JsArray<Object> listToJsonArray(Object... l) throws Throwable {
    JsArray<Object> ret = new JsArray<>();
    for (Object o : l) {
      setValue(ret, null, null, o);
    }
    return ret;
  }

  private Object setValue(JsArray<Object> jsArr, JsPropertyMap<Object> jsObj, String attr, Object val) {
    if (val == null) {
      return null;
    }

    try {
      if (val instanceof Number) {
        val = ((Number) val).doubleValue();
      } else if (val instanceof Date) {
        val = ((Date) val).getTime();
      } else if (val instanceof IsProperties) {
        val = ((IsProperties) val).getDataImpl();
      } else if (val.getClass().isArray() || val instanceof List) {
        val =
            listToJsonArray(val.getClass().isArray() ? (Object[]) val : ((List<?>) val).toArray());
      } else if (val instanceof Function) {
        val = new JreJsonFunction((Function) val);
      }

      if (jsObj != null) {
        jsObj.set(attr, val);
        return jsObj;
      } else {
        jsArr.push(val);
        return jsArr;
      }
    } catch (Throwable e) {
      e.printStackTrace();
    }
    return null;
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
    String mname = method.getName();
    Class<?>[] classes = method.getParameterTypes();
    int largs = classes.length;

    Name name = method.getAnnotation(Name.class);
    String attr = name != null ? name.value() : methodName2AttrName(mname);

    if ("getFieldNames".equals(mname)) {
      JsArray<String> keys = JsObject.keys(jsonObject);
      List<String> keyList = new ArrayList<>();
      for (int i = 0; i < keys.getLength(); i++) {
        keyList.add(keys.getAt(i));
      }
      return keyList;
    } else if ("as".equals(mname)) {
      @SuppressWarnings("unchecked")
      Class<? extends JsonBuilder> clz = (Class<? extends JsonBuilder>) args[0];
      return jsonFactory.create(clz, jsonObject);
    } else if ("getJsonName".equals(mname)) {
      return JsonBuilderGenerator.classNameToJsonName(getDataBindingClassName(proxy.getClass()));
    } else if (mname.matches("getProperties|getDataImpl")) {
      return jsonObject;
    } else if (largs > 0 && ("parse".equals(mname) || "load".equals(mname))) {
      String json = String.valueOf(args[0]);
      if (largs > 1 && Boolean.TRUE.equals(args[1])) {
        json = Properties.wrapPropertiesString(json);
      }
      jsonObject = parseJson(json);
    } else if ("strip".equals(mname)) {
      stripProxy((JsonBuilder) proxy);
    } else if (mname.matches("toString")) {
      return jsonObject.toString();
    } else if (mname.matches("toJsonWithName")) {
      String jsonName =
          JsonBuilderGenerator.classNameToJsonName(getDataBindingClassName(proxy.getClass()));
      return "{\"" + jsonName + "\":" + jsonObject.toString() + "}";
    } else if (mname.matches("toJson")) {
      return jsonObject.toString();
    } else if ("toQueryString".equals(mname)) {
      return param(jsonObject);
    } else if (largs == 1 && mname.equals("get")) {
      Class<?> ret = method.getReturnType();
      attr = String.valueOf(args[0]);
      return getValue(null, 0, jsonObject, attr, ret, method);
    } else if (largs == 0 || mname.startsWith("get")) {
      Class<?> ret = method.getReturnType();
      return getValue(null, 0, jsonObject, attr, ret, method);
    } else if (largs == 2 && mname.equals("set")) {
      setValue(null, jsonObject, String.valueOf(args[0]), args[1]);
      return proxy;
    } else if (largs == 1 || mname.startsWith("set")) {
      setValue(null, jsonObject, attr, args[0]);
      return proxy;
    }
    return null;
  }

  public String methodName2AttrName(String s) {
    if (s.startsWith("get")) {
      return deCapitalize(s.substring(3));
    } else if (s.startsWith("set")) {
      return deCapitalize(s.substring(3));
    } else if (s.startsWith("is")) {
      return deCapitalize(s.substring(2));
    }
    return s;
  }

  private String deCapitalize(String s) {
    if (s.length() == 0) {
      return s;
    }
    return s.substring(0, 1).toLowerCase() + s.substring(1);
  }

  private void stripProxy(JsonBuilder proxy) throws Throwable {
    // Implementation for stripping proxy
  }

  private String getDataBindingClassName(Class<?> type) {
    return type.getName();
  }

  private String param(JsPropertyMap<Object> o) {
    StringBuilder sb = new StringBuilder();
    JsArray<String> keys = JsObject.keys(o);
    for (int i = 0; i < keys.getLength(); i++) {
      String key = keys.getAt(i);
      if (sb.length() > 0) {
        sb.append("&");
      }
      sb.append(key).append("=").append(o.get(key));
    }
    return sb.toString();
  }

  private HashSet<String> getAttributeNames(Method[] methods) {
    HashSet<String> names = new HashSet<>();
    for (Method method : methods) {
      names.add(methodName2AttrName(method.getName()));
    }
    return names;
  }

  private Hashtable<String, Method> getJsonBuilders(Method[] methods) {
    Hashtable<String, Method> builders = new Hashtable<>();
    for (Method method : methods) {
      if (JsonBuilder.class.isAssignableFrom(method.getReturnType())) {
        builders.put(methodName2AttrName(method.getName()), method);
      }
    }
    return builders;
  }
}
