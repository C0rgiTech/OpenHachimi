package dev.openhachimi.config;

import dev.openhachimi.utils.ResourcesList;
import dev.openhachimi.utils.render.font.FontRender;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;

public class FontManager {
   public static FontRender regular;
   public static FontRender bold;

   private FontManager() {
   }

   public static void init() {
      if (regular == null) {
         try {
            ByteBuffer pingfang = readFont("assets/hachimi/font/pingfang.ttf");
            if (pingfang != null) {
               regular = new FontRender(pingfang, 20, 0, 65535, 8192);
            }

            ByteBuffer boldBuf = readFont("assets/hachimi/font/bold.ttf");
            if (boldBuf != null) {
               bold = new FontRender(boldBuf, 22, 0, 255, 2048);
            }
         } catch (Throwable var2) {
         }
      }
   }

   private static ByteBuffer readFont(String name) {
      byte[] data = null;

      try {
         data = ResourcesList.resources.get(name);
      } catch (Throwable var3) {
         data = null;
      }

      if (data == null) {
         data = readClasspath("/" + name);
         if (data == null) {
            data = readClasspath(name);
         }
      }

      if (data == null) {
         return null;
      } else {
         ByteBuffer buf = BufferUtils.createByteBuffer(data.length);
         buf.put(data);
         buf.flip();
         return buf;
      }
   }

   public static boolean ready() {
      return regular != null;
   }

   private static byte[] readClasspath(String path) {
      InputStream in = null;

      Object t;
      try {
         in = FontRender.class.getResourceAsStream(path);
         if (in == null) {
            in = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
         }

         if (in != null) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];

            int len;
            while ((len = in.read(buffer)) > 0) {
               out.write(buffer, 0, len);
            }

            return out.toByteArray();
         }

         t = null;
      } catch (Throwable var16) {
         return null;
      } finally {
         if (in != null) {
            try {
               in.close();
            } catch (Throwable var15) {
            }
         }
      }

      return (byte[])t;
   }
}
