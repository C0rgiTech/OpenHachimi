/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class AntinickModule
extends Module {
    private static final Map<String, String> nickedPlayers = new ConcurrentHashMap<String, String>();
    private static final String TARGET_CHANNEL = null;
    private static final byte[] CHANNEL_BYTES;
    private static final String HANDLER_NAME = null;
    private final List<PayloadDecoder> decoders = Arrays.asList(new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntinickModule.this.decodeLobby(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntinickModule.this.decodeGame(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntinickModule.this.decodeZlib(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntinickModule.this.decodeJsonStart(data);
        }
    }, new PayloadDecoder(){

        @Override
        public String decode(byte[] data) {
            return AntinickModule.this.decodeRaw(data);
        }
    });
    private final Queue<byte[]> pendingPayload = new ConcurrentLinkedQueue<byte[]>();
    private Channel sniffChannel;

    public AntinickModule() {
        super("AntiNick", Category.MISC);
        this.subscribeTick(this::hTick);
    }

    static {
        CHANNEL_BYTES = "heypixel:s2cevent".getBytes(StandardCharsets.UTF_8);
    }

    public static String getRealName(Player player) {
        if (player == null) {
            return null;
        }
        return nickedPlayers.get(player.getGameProfile().name());
    }

    public static String getRealName(String tabName) {
        return tabName == null ? null : nickedPlayers.get(tabName);
    }

    private String decodeRaw(byte[] data) {
        return this.tryDecodeUTF8(data, 0);
    }

    @Override
    public void onEnable() {
        nickedPlayers.clear();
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
            String tabName = info.getProfile().name();
            if (!nickedPlayers.containsKey(tabName)) continue;
            String realName = nickedPlayers.get(tabName);
            String formatted = "\u00a7d[Nick] \u00a7f| " + tabName + " \u00a7b(" + realName + ")\u00a7r";
            info.setTabListDisplayName((Component)Component.literal((String)formatted));
        }
    }

    public static boolean isNicked(Player player) {
        if (player == null) {
            return false;
        }
        AntinickModule detector = ModuleManager.getModule(AntinickModule.class);
        return detector != null && detector.enabled && nickedPlayers.containsKey(player.getGameProfile().name());
    }

    private void handleJson(String jsonStr) {
        try {
            String uuid;
            String name;
            JsonObject playerObj;
            JsonObject json = JsonParser.parseString((String)jsonStr).getAsJsonObject();
            if (json.has("players") && json.get("players").isJsonObject()) {
                JsonObject players = json.getAsJsonObject("players");
                for (Map.Entry entry : players.entrySet()) {
                    playerObj = ((JsonElement)entry.getValue()).getAsJsonObject();
                    name = playerObj.has("name") ? playerObj.get("name").getAsString() : "Unknown";
                    uuid = playerObj.has("uuid") ? playerObj.get("uuid").getAsString() : (String)entry.getKey();
                    this.outputPlayerInfo(name, uuid);
                }
            }
            if (json.has("data") && json.get("data").isJsonObject()) {
                JsonObject data = json.getAsJsonObject("data");
                for (Map.Entry entry : data.entrySet()) {
                    if (!((JsonElement)entry.getValue()).isJsonObject() || !(playerObj = ((JsonElement)entry.getValue()).getAsJsonObject()).has("name") && !playerObj.has("uuid")) continue;
                    name = playerObj.has("name") ? playerObj.get("name").getAsString() : "Unknown";
                    uuid = playerObj.has("uuid") ? playerObj.get("uuid").getAsString() : (String)entry.getKey();
                    this.outputPlayerInfo(name, uuid);
                }
            }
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
        int pos = AntinickModule.indexOfChannel(buf, index, length);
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
        Channel channel = AntinickModule.channelOf(connection);
        if (channel == null || channel.pipeline().get("decoder") == null) {
            return;
        }
        if (channel.pipeline().get("hachimi_antinick") == null) {
            channel.pipeline().addBefore("decoder", "hachimi_antinick", (ChannelHandler)new ChannelInboundHandlerAdapter(){

                public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    if (msg instanceof ByteBuf) {
                        AntinickModule.this.scanFrame((ByteBuf)msg);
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

    private void outputPlayerInfo(String realName, String uuid) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return;
        }
        String tabName = null;
        boolean foundInTab = false;
        boolean nameMatches = false;
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            String infoUuid = info.getProfile().id().toString();
            String emptyStr = new String();
            if (!infoUuid.equals(uuid) && !infoUuid.replace("-", emptyStr).equals(uuid.replace("-", emptyStr))) continue;
            tabName = info.getProfile().name();
            foundInTab = true;
            nameMatches = tabName.equals(realName);
            break;
        }
        if (foundInTab && !nameMatches && tabName != null && !nickedPlayers.containsKey(tabName)) {
            nickedPlayers.put(tabName, realName);
        }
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

    public static boolean isNickedName(String tabName) {
        if (tabName == null) {
            return false;
        }
        AntinickModule detector = ModuleManager.getModule(AntinickModule.class);
        return detector != null && detector.enabled && nickedPlayers.containsKey(tabName);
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

    @FunctionalInterface
    private static interface PayloadDecoder {
        public String decode(byte[] var1);
    }
}

