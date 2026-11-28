/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.BooleanSetting;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.Connection;

public class AntistaffModule
extends Module {
    private final BooleanSetting autoLeaveGame = new BooleanSetting("AutoLeaveGame", true);
    private long lastFlagTime = 0L;
    private static final List<String> heypixelStaff = Arrays.asList("\u5996\u732b", "Andrewkrist", "BACs", "CandyApostle", "chunyi1", "CuteXiaoYY", "Davidsun", "\u53d5\u53e3\u4ed9\u6c14\u5c31\u98d8\u98d8", "\u4e1c\u6d77\u6797\u7687", "\u6296\u97f3_awa\u9a6c\u539f", "\u6597\u6218\u80dc\u4f5b", "\u67ab\u8427\u6797\u7136", "Fia9", "Fruit_Candy", "\u5e7f\u544a\u541bA", "\u54a9\u592a", "Henglie", "LamMolincen_", "Jay__Chou", "Kiana__24", "\u6795\u4e0a\u4e66\u4e36\u5851\u671b\u6708", "\u6d41\u5f71\u53ea\u4f1a\u5624\u5624\u5624", "\u7eff\u8c46\u5976", "Magician", "mc\u52a0\u8f7d", "MnamLeo_", "Kuri_Turgut", "\u4e03\u9e64\u3055\u3093", "Qiiiiiii", "qxtmlc99", "\u5723\u4e0a\u8363\u5149233", "\u795e\u5751\u4e4b\u9017", "\u971c\u6708\u6708OO", "Skyfoy", "Stellarcat", "\u5018\u82e5\u4e24\u6563\u4e0d\u5982\u4e24\u96be", "TempMono", "\u65e0\u91cf\u57df\u96ea", "\u5c0f\u532a", "\u5c0fH", "\u5c0f\u519b\u541b\u4e36\u5929\u4f7f\u4e4b\u7ffc", "xPir4te_", "\u865a\u7a7a", "\u6795\u4e0a\u4e66\u4e36\u50b2\u5bd2", "\u6795\u4e0a\u4e66\u4e36\u96ea\u591c", "\u6795\u4e0a\u4e66\u4e36\u4e2d\u4e8c\u5c11\u5e74DL", "\u7eff\u8c46\u4e43SAMA", "nightbary", "\u4f53\u8d34\u7684\u70bc\u91d1\u672f\u96c0", "StarNO1", "\u5c0f\u5996\u732b", "\u5996\u732b\u7684PC\u53f7", "\u5c0fH\u4feebug", "xiaotufei", "\u5143\u5bb5", "CuteGirlQlQl", "\u5f69\u7b14", "\u5e03\u5409\u5c9b\u6253\u5de5\u4ed4", "\u5143\u5bb5\u7684\u6d4b\u8bd5\u53f7", "\u6291\u90c1\u7684\u5143\u5bb5", "\u5143\u5bb5\u7761\u4e0d\u9192", "\u6296\u97f3\u4e36\u5c0f\u532a", "\u7ec3\u4e66\u6cd5\u7684\u82e6\u529b\u6015", "KiKiAman", "WS\u6545", "\u5f69\u7b14qwq", "\u7ba1\u7406\u5458-1", "\u7ba1\u7406\u5458-2", "\u7ba1\u7406\u5458-3", "\u7ba1\u7406\u5458-4", "\u7ba1\u7406\u5458-5", "\u7ba1\u7406\u5458-6", "\u7ba1\u7406\u5458-7", "\u7ba1\u7406\u5458-8", "\u7ba1\u7406\u5458-9", "\u7ba1\u7406\u5458-10", "\u5929\u4f7f", "\u827e\u7c73\u4e3d", "\u53ef\u6bd4\u4e0d\u6765\u55ef\u5fd1", "\u9e21\u4f60\u592a\u7f8e", "\u795e\u4f26\u5b50", "\u9a6c\u54e5\u4e50", "\u5723\u4e0a\u8363\u8000233", "\u5471\u592a", "\u5de7\u514b\u5e03\u4e01", "\u53fc\u53e3\u4ed9\u6c14\u5c31\u98d8\u98d8", "\u4e09\u56fd\u6740", "\u6795\u4e0a\u4e66\u4e36\u5851\u5851\u6708", "\u4e2d\u4e8c\u5c11\u5e74DL", "mengchen3884");
    private static final String TARGET_CHANNEL = null;
    private static final byte[] CHANNEL_BYTES;
    private static final String HANDLER_NAME = null;
    private final List<PayloadDecoder> decoders = Arrays.asList(new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntistaffModule.this.decodeLobby(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntistaffModule.this.decodeGame(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntistaffModule.this.decodeZlib(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntistaffModule.this.decodeJsonStart(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntistaffModule.this.decodeRaw(data);
        }
    });
    private final Queue<byte[]> pendingPayload = new ConcurrentLinkedQueue<byte[]>();
    private Channel sniffChannel;

    public AntistaffModule() {
        super("AntiStaff", Category.MISC);
        this.subscribeTick(this::hTick);
        this.values.add(this.autoLeaveGame);
    }

    static {
        CHANNEL_BYTES = "heypixel:s2cevent".getBytes(StandardCharsets.UTF_8);
    }

    private String decodeRaw(byte[] data) {
        return this.tryDecodeUTF8(data, 0);
    }

    @Override
    public void onEnable() {
        this.pendingPayload.clear();
        this.sniffChannel = null;
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return;
        }
        this.ensureSniffer(mc);
        this.consumePayload();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            String name;
            if (info.getProfile() == null || (name = info.getProfile().name()) == null || !heypixelStaff.contains(name)) continue;
            this.onStaffDetected(name);
        }
    }

    private void handleJson(String jsonStr) {
        try {
            JsonObject json = JsonParser.parseString((String)jsonStr).getAsJsonObject();
            this.checkJsonForStaff(json, "players");
            this.checkJsonForStaff(json, "data");
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private String decodeZlib(byte[] data) {
        int pos = this.findZlibHeader(data);
        if (pos >= 0) {
            return this.decompressZlib(data, pos);
        }
        return null;
    }

    private static Channel channelOf(Connection connection) {
        for (Field field : Connection.class.getDeclaredFields()) {
            if (!Channel.class.isAssignableFrom(field.getType())) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(connection);
                if (!(value instanceof Channel)) continue;
                return (Channel)value;
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return null;
    }

    private String decodeGame(byte[] data) {
        if (data.length < 2) {
            return null;
        }
        if ((data[0] & 0xFF) != 233) {
            return null;
        }
        return this.tryDecodeUTF8(data, 1);
    }

    private void scanFrame(ByteBuf buf) {
        int index = buf.readerIndex();
        int length = buf.readableBytes();
        if (length <= CHANNEL_BYTES.length) {
            return;
        }
        int pos = AntistaffModule.indexOfChannel(buf, index, length);
        if (pos < 0) {
            return;
        }
        int start = pos + CHANNEL_BYTES.length;
        int size = length - start;
        if (size <= 0) {
            return;
        }
        byte[] payload = new byte[size];
        buf.getBytes(index + start, payload);
        if (this.pendingPayload.size() < 16) {
            this.pendingPayload.offer(payload);
        }
    }

    public static boolean isStaff(String name) {
        if (name == null) {
            return false;
        }
        AntistaffModule module = ModuleManager.getModule(AntistaffModule.class);
        return module != null && module.enabled && heypixelStaff.contains(name);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private String decompressZlib(byte[] data, int offset) {
        Inflater inflater = new Inflater();
        inflater.setInput(data, offset, data.length - offset);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        try {
            String result;
            int len22;
            while (!inflater.finished() && (len22 = inflater.inflate(buf)) != 0) {
                baos.write(buf, 0, len22);
            }
            String string = result = new String(baos.toByteArray(), StandardCharsets.UTF_8);
            return string;
        }
        catch (DataFormatException e) {
            String string;
            String string2 = string = null;
            return string2;
        }
        finally {
            inflater.end();
        }
    }

    private void consumePayload() {
        byte[] raw;
        while ((raw = this.pendingPayload.poll()) != null) {
            String jsonStr = null;
            Iterator<PayloadDecoder> iterator = this.decoders.iterator();
            while (iterator.hasNext() && !this.isProbablyJson(jsonStr = iterator.next().decode(raw))) {
            }
            if (!this.isProbablyJson(jsonStr)) continue;
            this.handleJson(jsonStr);
        }
    }

    private void ensureSniffer(Minecraft mc) {
        if (this.sniffChannel != null && this.sniffChannel.isActive()) {
            return;
        }
        this.sniffChannel = null;
        if (mc.getConnection() == null) {
            return;
        }
        Connection connection = mc.getConnection().getConnection();
        if (connection == null) {
            return;
        }
        Channel channel = AntistaffModule.channelOf(connection);
        if (channel == null || channel.pipeline().get("decoder") == null) {
            return;
        }
        if (channel.pipeline().get("hachimi_antistaff") == null) {
            channel.pipeline().addBefore("decoder", "hachimi_antistaff", (ChannelHandler)new ChannelInboundHandlerAdapter(){

                public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    if (msg instanceof ByteBuf) {
                        AntistaffModule.this.scanFrame((ByteBuf)msg);
                    }
                    super.channelRead(ctx, msg);
                }
            });
        }
        this.sniffChannel = channel;
    }

    private static int indexOfChannel(ByteBuf buf, int index, int length) {
        int limit = length - CHANNEL_BYTES.length;
        for (int i = 0; i <= limit; ++i) {
            int j;
            for (j = 0; j < CHANNEL_BYTES.length && buf.getByte(index + i + j) == CHANNEL_BYTES[j]; ++j) {
            }
            if (j != CHANNEL_BYTES.length) continue;
            return i;
        }
        return -1;
    }

    private boolean isProbablyJson(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        return (str = str.trim()).startsWith("{") || str.startsWith("[");
    }

    private boolean isZlibHeaderAt(byte[] data, int offset) {
        if (offset >= data.length - 1) {
            return false;
        }
        int b0 = data[offset] & 0xFF;
        int b1 = data[offset + 1] & 0xFF;
        return b0 == 120 && (b1 == 1 || b1 == 156 || b1 == 218);
    }

    private String tryDecodeUTF8(byte[] bytes, int offset) {
        if (offset >= bytes.length) {
            return null;
        }
        try {
            return new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
        }
        catch (Exception e) {
            return null;
        }
    }

    private String decodeLobby(byte[] data) {
        if (data.length < 6) {
            return null;
        }
        if ((data[0] & 0xFF) != 250) {
            return null;
        }
        if (!this.isZlibHeaderAt(data, 5)) {
            return null;
        }
        return this.decompressZlib(data, 5);
    }

    private int findJsonStart(byte[] data) {
        for (int i = 0; i < data.length; ++i) {
            if (data[i] != 123 && data[i] != 91) continue;
            return i;
        }
        return -1;
    }

    private void onStaffDetected(String staffName) {
        long current = System.currentTimeMillis();
        if (current - this.lastFlagTime > 5000L) {
            Notifications.show("Staff Detected: " + staffName, Notifications.NotificationType.WARNING, 15000);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.gameMode != null && ((Boolean)this.autoLeaveGame.get()).booleanValue()) {
                mc.player.connection.sendCommand("hub");
            }
            this.lastFlagTime = current;
        }
    }

    private String decodeJsonStart(byte[] data) {
        int start = this.findJsonStart(data);
        if (start >= 0) {
            return this.tryDecodeUTF8(data, start);
        }
        return null;
    }

    private int findZlibHeader(byte[] data) {
        for (int i = 0; i < data.length - 1; ++i) {
            if (!this.isZlibHeaderAt(data, i)) continue;
            return i;
        }
        return -1;
    }

    private void checkJsonForStaff(JsonObject root, String key) {
        if (!root.has(key) || !root.get(key).isJsonObject()) {
            return;
        }
        JsonObject container = root.getAsJsonObject(key);
        for (Map.Entry entry : container.entrySet()) {
            JsonObject playerObj = ((JsonElement)entry.getValue()).getAsJsonObject();
            String name = playerObj.has("name") ? playerObj.get("name").getAsString() : null;
            if (name == null || !heypixelStaff.contains(name)) continue;
            this.onStaffDetected(name);
        }
    }

    private static interface PayloadDecoder {
        public String decode(byte[] var1);
    }
}

