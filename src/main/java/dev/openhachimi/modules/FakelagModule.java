/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.ListSetting;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import java.lang.reflect.Field;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public class FakelagModule
extends Module {
    private static final String HANDLER_NAME = null;
    private final ListSetting delay = new ListSetting("Delay", 250, 50, 2000);
    private final Queue<Delayed> queue = new ConcurrentLinkedQueue<Delayed>();
    private ChannelDuplexHandler handler;
    private Channel channel;
    private Thread worker;
    private volatile boolean running;

    public FakelagModule() {
        super("FakeLag", Category.MISC);
        this.subscribeWorldChange(this::hWorldChange);
        this.values.add(this.delay);
    }

    private void remove() {
        try {
            if (this.channel != null && this.channel.pipeline().get("hachimi_fakelag") != null) {
                this.channel.pipeline().remove("hachimi_fakelag");
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        this.handler = null;
        this.channel = null;
    }

    private void drain() {
        Delayed d;
        long now = System.currentTimeMillis();
        while ((d = this.queue.peek()) != null && now >= d.at) {
            this.queue.poll();
            this.send(d);
        }
    }

    @Override
    public void onEnable() {
        this.queue.clear();
        this.inject();
        this.startWorker();
    }

    @Override
    public void onDisable() {
        this.stopWorker();
        this.flushAll();
        this.remove();
        this.queue.clear();
    }

    private static Channel channelOf(Connection conn) {
        for (String name : new String[]{"channel", "hashCode"}) {
            try {
                Field f = Connection.class.getDeclaredField(name);
                f.setAccessible(true);
                Object v = f.get(conn);
                if (!(v instanceof Channel)) continue;
                return (Channel)v;
            }
            catch (Throwable f) {
                // empty catch block
            }
        }
        for (Field f : Connection.class.getDeclaredFields()) {
            try {
                f.setAccessible(true);
                Object v = f.get(conn);
                if (!(v instanceof Channel)) continue;
                return (Channel)v;
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return null;
    }

    private void stopWorker() {
        this.running = false;
        if (this.worker != null) {
            this.worker.interrupt();
            try {
                this.worker.join(1000L);
            }
            catch (InterruptedException interruptedException) {
                // empty catch block
            }
            this.worker = null;
        }
    }

    private void flushAll() {
        Delayed d;
        while ((d = this.queue.poll()) != null) {
            this.send(d);
        }
    }

    private void send(Delayed d) {
        try {
            if (d.ctx != null && d.ctx.channel().isActive()) {
                d.ctx.write(d.packet, d.promise);
                d.ctx.flush();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void inject() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null) {
                return;
            }
            Connection conn = mc.getConnection().getConnection();
            if (conn == null) {
                return;
            }
            this.channel = FakelagModule.channelOf(conn);
            if (this.channel == null) {
                return;
            }
            if (this.channel.pipeline().get("hachimi_fakelag") != null) {
                return;
            }
            this.handler = new ChannelDuplexHandler(){

                public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                    if (!FakelagModule.this.enabled || !(msg instanceof Packet)) {
                        super.write(ctx, msg, promise);
                        return;
                    }
                    long at = System.currentTimeMillis() + (long)((Integer)FakelagModule.this.delay.get()).intValue();
                    FakelagModule.this.queue.offer(new Delayed((Packet)msg, at, ctx, promise));
                }
            };
            if (this.channel.pipeline().get("packet_handler") != null) {
                this.channel.pipeline().addBefore("packet_handler", "hachimi_fakelag", (ChannelHandler)this.handler);
            } else if (this.channel.pipeline().get("encoder") != null) {
                this.channel.pipeline().addBefore("encoder", "hachimi_fakelag", (ChannelHandler)this.handler);
            } else {
                this.channel.pipeline().addFirst("hachimi_fakelag", (ChannelHandler)this.handler);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void hWorldChange() {
        this.queue.clear();
        this.remove();
        if (this.enabled) {
            this.inject();
        }
    }

    private void startWorker() {
        this.running = true;
        this.worker = new Thread(new Runnable(){

            @Override
            public void run() {
                while (FakelagModule.this.running) {
                    try {
                        FakelagModule.this.drain();
                        Thread.sleep(5L);
                    }
                    catch (InterruptedException e) {
                        break;
                    }
                    catch (Throwable throwable) {
                    }
                }
            }
        }, "hachimi-fakelag");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    private static final class Delayed {
        final Packet<?> packet;
        final long at;
        final ChannelHandlerContext ctx;
        final ChannelPromise promise;

        Delayed(Packet<?> packet, long at, ChannelHandlerContext ctx, ChannelPromise promise) {
            this.packet = packet;
            this.at = at;
            this.ctx = ctx;
            this.promise = promise;
        }
    }
}

