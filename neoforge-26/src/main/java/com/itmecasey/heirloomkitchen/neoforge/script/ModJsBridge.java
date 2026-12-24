package com.itmecasey.heirloomkitchen.neoforge.script;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import org.slf4j.LoggerFactory;

/** Adds the {@code HeirloomKitchen} global to ModJS scripts when ModJS is installed. Everything is by reflection. */
public final class ModJsBridge {
    private ModJsBridge() {
    }

    public static boolean install() {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> bindings = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Class<?> object = Class.forName("org.mozilla.javascript.ScriptableObject");
            Method toJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = object.getMethod("putProperty", scriptable, String.class, Object.class);
            Object proxy = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, (self, method, args) -> {
                switch (method.getName()) {
                    case "toString":
                        return "HeirloomKitchen bindings";
                    case "hashCode":
                        return System.identityHashCode(self);
                    case "equals":
                        return self == args[0];
                    case "install":
                        String type = String.valueOf(args[0]);
                        if (!type.equals("CLIENT")) {
                            // a reload builds a new scope; its old listeners must not stack
                            Scripts.clear(type);
                            put.invoke(null, args[2], "HeirloomKitchen", toJs.invoke(null, new Scripts.Api(type), args[2]));
                        }
                        return null;
                    default:
                        return null;
                }
            });
            bindings.getMethod("register", provider).invoke(null, proxy);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("Heirloom Kitchen").warn("ModJS is installed but its bindings could not be added: {}", e.toString());
            return false;
        }
    }
}
