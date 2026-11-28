package com.sdust.erke.miuix;

import android.content.SharedPreferences;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;

import java.util.List;

/**
 * 用 Rhino 运行用户自定义 JavaScript（解释模式）。
 *
 * 暴露给脚本的对象：
 *   log(...)                    输出一行
 *   prefs.get(key) / set(k,v) / remove(k)   读写当前账号的本地设置
 *   account.current() / user() / list()     当前账号信息
 *   app.version / app.packageName           应用信息
 */
public final class ScriptRunner {
    private ScriptRunner() {}

    private interface F {
        Object apply(Object[] args);
    }

    public static String run(android.content.Context c, String code) {
        final StringBuilder logs = new StringBuilder();
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.enter();
        try {
            cx.setOptimizationLevel(-1);
            cx.setLanguageVersion(org.mozilla.javascript.Context.VERSION_ES6);
            Scriptable scope = cx.initStandardObjects();

            ScriptableObject.putProperty(scope, "log", fn(args -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < args.length; i++) {
                    if (i > 0) sb.append(' ');
                    sb.append(ScriptRuntime.toString(args[i]));
                }
                logs.append(sb).append('\n');
                return Undefined.instance;
            }));

            final SharedPreferences sp = c.getSharedPreferences("erke", android.content.Context.MODE_PRIVATE);
            Scriptable prefs = cx.newObject(scope);
            ScriptableObject.putProperty(prefs, "get", fn(args -> {
                if (args.length == 0) return Undefined.instance;
                String v = sp.getString(ScriptRuntime.toString(args[0]), null);
                return v == null ? Undefined.instance : v;
            }));
            ScriptableObject.putProperty(prefs, "set", fn(args -> {
                if (args.length >= 2) {
                    String k = ScriptRuntime.toString(args[0]);
                    Object v = args[1];
                    SharedPreferences.Editor e = sp.edit();
                    if (v instanceof Boolean) {
                        e.putBoolean(k, (Boolean) v);
                    } else if (v instanceof Number) {
                        double d = ((Number) v).doubleValue();
                        if (d == Math.rint(d) && Math.abs(d) < Integer.MAX_VALUE) {
                            e.putInt(k, (int) d);
                        } else {
                            e.putFloat(k, (float) d);
                        }
                    } else {
                        e.putString(k, ScriptRuntime.toString(v));
                    }
                    e.apply();
                }
                return Undefined.instance;
            }));
            ScriptableObject.putProperty(prefs, "getBool", fn(args -> {
                if (args.length == 0) return false;
                boolean def = args.length >= 2 && ScriptRuntime.toBoolean(args[1]);
                return sp.getBoolean(ScriptRuntime.toString(args[0]), def);
            }));
            ScriptableObject.putProperty(prefs, "getInt", fn(args -> {
                if (args.length == 0) return 0;
                int def = args.length >= 2 ? (int) ScriptRuntime.toNumber(args[1]) : 0;
                return sp.getInt(ScriptRuntime.toString(args[0]), def);
            }));
            ScriptableObject.putProperty(prefs, "remove", fn(args -> {
                if (args.length >= 1) {
                    sp.edit().remove(ScriptRuntime.toString(args[0])).apply();
                }
                return Undefined.instance;
            }));
            ScriptableObject.putProperty(scope, "prefs", prefs);

            Scriptable account = cx.newObject(scope);
            ScriptableObject.putProperty(account, "current", fn(args -> Accounts.currentId(c)));
            ScriptableObject.putProperty(account, "user", fn(args -> {
                String u = sp.getString("user", "");
                return u == null ? "" : u;
            }));
            ScriptableObject.putProperty(account, "list", fn(args -> {
                List<String> ids = Accounts.ids(c);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ids.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(ids.get(i));
                }
                return sb.toString();
            }));
            ScriptableObject.putProperty(scope, "account", account);

            Scriptable app = cx.newObject(scope);
            String ver = "";
            try {
                ver = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            } catch (Exception ignored) {
            }
            ScriptableObject.putProperty(app, "version", ver == null ? "" : ver);
            ScriptableObject.putProperty(app, "packageName", c.getPackageName());
            ScriptableObject.putProperty(scope, "app", app);

            Object result = cx.evaluateString(scope, code == null ? "" : code, "script.js", 1, null);
            if (result != null && result != Undefined.instance) {
                logs.append("=> ").append(org.mozilla.javascript.Context.toString(result)).append('\n');
            }
        } catch (Throwable t) {
            String msg = t.getMessage();
            logs.append("错误：").append(msg == null ? t.getClass().getSimpleName() : msg).append('\n');
        } finally {
            org.mozilla.javascript.Context.exit();
        }
        String out = logs.toString();
        return out.isEmpty() ? "（无输出）" : out;
    }

    private static BaseFunction fn(F f) {
        return new BaseFunction() {
            @Override
            public Object call(org.mozilla.javascript.Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                return f.apply(args);
            }
        };
    }
}
