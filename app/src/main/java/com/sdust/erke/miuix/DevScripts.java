package com.sdust.erke.miuix;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 开发者选项里的自定义脚本存储：每个脚本是 filesDir/dev_scripts 下的一个 .js 文件。 */
public final class DevScripts {
    private static final String DIR = "dev_scripts";

    private DevScripts() {}

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), DIR);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static List<String> names(Context c) {
        List<String> out = new ArrayList<>();
        File[] fs = dir(c).listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile() && f.getName().endsWith(".js")) {
                    out.add(f.getName().substring(0, f.getName().length() - 3));
                }
            }
        }
        Collections.sort(out);
        return out;
    }

    public static int count(Context c) {
        return names(c).size();
    }

    public static String read(Context c, String name) {
        File f = file(c, name);
        if (!f.exists()) return "";
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean save(Context c, String name, String code) {
        String n = sanitize(name);
        if (n.isEmpty()) return false;
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file(c, n)), StandardCharsets.UTF_8)) {
            w.write(code == null ? "" : code);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void rename(Context c, String oldName, String newName) {
        String oldN = sanitize(oldName);
        String newN = sanitize(newName);
        if (oldN.isEmpty() || newN.isEmpty() || oldN.equals(newN)) return;
        File a = file(c, oldN);
        File b = file(c, newN);
        if (a.exists() && !b.exists()) a.renameTo(b);
    }

    public static void delete(Context c, String name) {
        file(c, name).delete();
    }

    private static File file(Context c, String name) {
        return new File(dir(c), sanitize(name) + ".js");
    }

    private static String sanitize(String s) {
        if (s == null) return "";
        String n = s.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        return n.length() > 60 ? n.substring(0, 60) : n;
    }
}
