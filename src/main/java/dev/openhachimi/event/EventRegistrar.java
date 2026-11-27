/*
 * Decompiled with CFR.
 */
package dev.openhachimi.event;

import dev.openhachimi.command.CommandManager;
import dev.openhachimi.config.ConfigLoadManager;
import dev.openhachimi.event.ModuleEventBus;
import dev.openhachimi.modules.ChatoverlayModule;
import dev.openhachimi.modules.DisablebossbarModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.modules.NametagsModule;
import dev.openhachimi.modules.NicknameModule;
import dev.openhachimi.modules.NofovModule;
import dev.openhachimi.modules.PotionHudModule;
import dev.openhachimi.modules.ScoreboardhudModule;
import dev.openhachimi.utils.W2SUtil;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.rotation.RotationManager;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.FrameGraphSetupEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class EventRegistrar {
    private boolean nettyInjected = false;
    public static boolean lastSprint = false;
    private Vec3 savedVelocity = null;
    private boolean restoreVelocity = false;
    public static boolean isSkipping = false;
    private static double skipX;
    private static double skipY;
    private static double skipZ;
    private static double skipMX;
    private static double skipMY;
    private static double skipMZ;
    public static boolean bypassPacketEvent;
    private static final Field MOVE_VECTOR;

    static {
        MOVE_VECTOR = EventRegistrar.resolveMoveVector();
        bypassPacketEvent = false;
    }

    public static void register() {
        EventRegistrar handler = new EventRegistrar();
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ComputeFovModifierEvent.class, (Consumer)new Consumer<ComputeFovModifierEvent>(){

            @Override
            public void accept(ComputeFovModifierEvent event) {
                NofovModule.apply(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientTickEvent.Pre.class, (Consumer)new Consumer<ClientTickEvent.Pre>(){

            @Override
            public void accept(ClientTickEvent.Pre event) {
                handler.onTick(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientTickEvent.Post.class, (Consumer)new Consumer<ClientTickEvent.Post>(){

            @Override
            public void accept(ClientTickEvent.Post event) {
                handler.onTick(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerTickEvent.Pre.class, (Consumer)new Consumer<PlayerTickEvent.Pre>(){

            @Override
            public void accept(PlayerTickEvent.Pre event) {
                handler.onPlayerTick(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerTickEvent.Post.class, (Consumer)new Consumer<PlayerTickEvent.Post>(){

            @Override
            public void accept(PlayerTickEvent.Post event) {
                handler.onPlayerTick(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, InputEvent.Key.class, (Consumer)new Consumer<InputEvent.Key>(){

            @Override
            public void accept(InputEvent.Key event) {
                handler.onKey(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, MovementInputUpdateEvent.class, (Consumer)new Consumer<MovementInputUpdateEvent>(){

            @Override
            public void accept(MovementInputUpdateEvent event) {
                handler.onMovementInput(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, FrameGraphSetupEvent.class, (Consumer)new Consumer<FrameGraphSetupEvent>(){

            @Override
            public void accept(FrameGraphSetupEvent event) {
                W2SUtil.setMatrices(event.getModelViewMatrix(), event.getProjectionMatrix());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderLevelStageEvent.AfterTranslucentBlocks.class, (Consumer)new Consumer<RenderLevelStageEvent.AfterTranslucentBlocks>(){

            @Override
            public void accept(RenderLevelStageEvent.AfterTranslucentBlocks event) {
                handler.onRender3D(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiEvent.Post.class, (Consumer)new Consumer<RenderGuiEvent.Post>(){

            @Override
            public void accept(RenderGuiEvent.Post event) {
                handler.onRender(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Render.Pre.class, (Consumer)new Consumer<ScreenEvent.Render.Pre>(){

            @Override
            public void accept(ScreenEvent.Render.Pre event) {
                if (handler.onScreenRenderPre(event)) {
                    event.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.MouseScrolled.Pre.class, (Consumer)new Consumer<ScreenEvent.MouseScrolled.Pre>(){

            @Override
            public void accept(ScreenEvent.MouseScrolled.Pre event) {
                handler.onMouseScrolled(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiLayerEvent.Pre.class, (Consumer)new Consumer<RenderGuiLayerEvent.Pre>(){

            @Override
            public void accept(RenderGuiLayerEvent.Pre event) {
                handler.onRenderOverlay(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderNameTagEvent.CanRender.class, (Consumer)new Consumer<RenderNameTagEvent.CanRender>(){

            @Override
            public void accept(RenderNameTagEvent.CanRender event) {
                handler.onRenderNameTag(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientChatEvent.class, (Consumer)new Consumer<ClientChatEvent>(){

            @Override
            public void accept(ClientChatEvent event) {
                handler.onChat(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientChatReceivedEvent.class, (Consumer)new Consumer<ClientChatReceivedEvent>(){

            @Override
            public void accept(ClientChatReceivedEvent event) {
                handler.onChatReceived(event);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ItemTooltipEvent.class, (Consumer)new Consumer<ItemTooltipEvent>(){

            @Override
            public void accept(ItemTooltipEvent event) {
                NicknameModule.rewriteTooltip(event.getToolTip());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, EntityJoinLevelEvent.class, (Consumer)new Consumer<EntityJoinLevelEvent>(){

            @Override
            public void accept(EntityJoinLevelEvent event) {
                if (event.getEntity() == Minecraft.getInstance().player) {
                    ModuleManager.onWorldChange();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class, (Consumer)new Consumer<ClientPlayerNetworkEvent.LoggingOut>(){

            @Override
            public void accept(ClientPlayerNetworkEvent.LoggingOut event) {
                ModuleManager.onWorldChange();
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, AttackEntityEvent.class, (Consumer)new Consumer<AttackEntityEvent>(){

            @Override
            public void accept(AttackEntityEvent event) {
                handler.onAttackEntity(event);
            }
        });
    }

    public void onRender3D(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        ModuleManager.lastRenderEvent = event;
        ModuleManager.onRender3D();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void onRender(RenderGuiEvent.Post event) {
        DeltaTracker delta = event.getPartialTick();
        float partialTick = delta == null ? 1.0f : delta.getGameTimeDeltaPartialTick(false);
        RenderContext.begin(event.getGuiGraphics());
        try {
            ModuleManager.onRender2D(event.getGuiGraphics(), partialTick);
        }
        finally {
            RenderContext.end();
        }
    }

    public void onTick(ClientTickEvent.Pre event) {
        this.ensureNettyInjected();
        ModuleManager.onPreTick();
    }

    public void onTick(ClientTickEvent.Post event) {
        this.ensureNettyInjected();
        ModuleManager.onTick();
    }

    public void onChat(ClientChatEvent event) {
        String msg = event.getMessage();
        if (msg == null) {
            return;
        }
        if (CommandManager.matches(msg)) {
            event.setCanceled(true);
            CommandManager.execute(msg);
            return;
        }
        if (msg.startsWith(".bind ")) {
            event.setCanceled(true);
            String[] args = msg.split(" ");
            if (args.length >= 3) {
                String moduleName = args[1];
                String keyStr = args[2];
                Module targetModule = ModuleManager.getModule(moduleName);
                if (targetModule != null) {
                    int keyCode = 0;
                    if (keyStr.length() == 1) {
                        keyCode = Character.toUpperCase(keyStr.charAt(0));
                    } else {
                        try {
                            keyCode = Integer.parseInt(keyStr);
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                    }
                    targetModule.key = keyCode;
                    ConfigLoadManager.getInstance().saveConfig();
                }
            }
        }
    }

    public void onKey(InputEvent.Key event) {
        if (event.getAction() == 1 && Minecraft.getInstance().screen == null) {
            boolean changed = false;
            for (Module module : ModuleManager.modules) {
                if (module.key == 0 || module.key != event.getKey()) continue;
                module.toggle();
                changed = true;
            }
            for (ModuleEventBus.Entry entry : ModuleEventBus.KEY_PRESSED) {
                if (!entry.owner.enabled) continue;
                try {
                    ((ModuleEventBus.KeyHandler)entry.handler).onEvent(event.getKey());
                }
                catch (Throwable throwable) {}
            }
            if (changed) {
                try {
                    ConfigLoadManager.getInstance().saveConfig();
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
        }
    }

    public void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        ModuleManager.onMouseScrolled(event);
    }

    private void ensureNettyInjected() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null || mc.getConnection().getConnection() == null) {
            this.nettyInjected = false;
            return;
        }
        if (this.nettyInjected) {
            return;
        }
        try {
            ChannelPipeline pipeline = mc.getConnection().getConnection().channel().pipeline();
            String handlerName = "appender_legacy";
            if (pipeline.get(handlerName) == null) {
                pipeline.addBefore("packet_handler", handlerName, (ChannelHandler)new ChannelDuplexHandler(){

                    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                        if (msg instanceof Packet) {
                            if (bypassPacketEvent) {
                                super.write(ctx, msg, promise);
                                return;
                            }
                            if (isSkipping && msg instanceof ServerboundMovePlayerPacket) {
                                return;
                            }
                            Object out = ModuleManager.transformOutgoingPacket(msg);
                            if (out == null) {
                                return;
                            }
                            super.write(ctx, out, promise);
                            return;
                        }
                        super.write(ctx, msg, promise);
                    }

                    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                        if (msg instanceof Packet && ModuleManager.onIncomingPacket((Packet)msg)) {
                            return;
                        }
                        super.channelRead(ctx, msg);
                    }
                });
            }
            this.nettyInjected = true;
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    public boolean onScreenRenderPre(ScreenEvent.Render.Pre event) {
        return ModuleManager.onScreenRenderPre(event);
    }

    public void onPlayerTick(PlayerTickEvent.Post event) {
        this.handlePlayerTick(new PlayerPhaseContext(PlayerPhaseContext.Phase.END, event.getEntity()));
    }

    public void onPlayerTick(PlayerTickEvent.Pre event) {
        this.handlePlayerTick(new PlayerPhaseContext(PlayerPhaseContext.Phase.START, event.getEntity()));
    }

    public void onRenderNameTag(RenderNameTagEvent.CanRender event) {
        Component original;
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() == mc.player && NicknameModule.active() && (original = event.getOriginalContent()) != null) {
            event.setContent(NicknameModule.rewrite(original));
        }
        if (NametagsModule.isRenderingNameTag(event.getEntity())) {
            event.setCanRender(TriState.FALSE);
        }
    }

    public void onAttackEntity(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() == mc.player) {
            ModuleManager.onAttackEntity(event);
            AttackSlowdownEvent slowdownEvent = new AttackSlowdownEvent();
            ModuleManager.onAttackSlowdown(slowdownEvent);
            if (slowdownEvent.isCanceled()) {
                lastSprint = mc.player.isSprinting();
                this.savedVelocity = mc.player.getDeltaMovement();
                this.restoreVelocity = true;
            }
        }
    }

    public void onMovementInput(MovementInputUpdateEvent event) {
        ClientInput input = event.getInput();
        RotationManager.fixInput(input);
        ModuleManager.onMovementInput(input);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isUsingItem() && !mc.player.isPassenger()) {
            SlowdownEvent slowdownEvent = new SlowdownEvent(true);
            ModuleManager.onSlowdown(slowdownEvent);
            if (!slowdownEvent.isUsingItem()) {
                EventRegistrar.scaleMoveVector(input, 5.0f);
            }
        }
    }

    public void onRenderOverlay(RenderGuiLayerEvent.Pre event) {
        Identifier name = event.getName();
        if (VanillaGuiLayers.CHAT.equals((Object)name)) {
            ChatoverlayModule chat = ModuleManager.getModule(ChatoverlayModule.class);
            if (chat != null && chat.enabled) {
                event.setCanceled(true);
            }
            return;
        }
        if (VanillaGuiLayers.BOSS_OVERLAY.equals((Object)name)) {
            if (DisablebossbarModule.active()) {
                event.setCanceled(true);
            }
            return;
        }
        if (VanillaGuiLayers.EFFECTS.equals((Object)name)) {
            PotionHudModule potionDisplay = ModuleManager.getModule(PotionHudModule.class);
            if (potionDisplay != null && potionDisplay.enabled) {
                event.setCanceled(true);
            }
            return;
        }
        NicknameModule nickname = ModuleManager.getModule(NicknameModule.class);
        if (VanillaGuiLayers.SCOREBOARD_SIDEBAR.equals((Object)name)) {
            ScoreboardhudModule scoreboard = ModuleManager.getModule(ScoreboardhudModule.class);
            if (scoreboard != null && scoreboard.enabled) {
                event.setCanceled(true);
            }
            return;
        }
        if (nickname == null || !nickname.enabled) {
            return;
        }
        if (VanillaGuiLayers.SELECTED_ITEM_NAME.equals((Object)name) && nickname.renderItemName(event.getGuiGraphics())) {
            event.setCanceled(true);
        }
    }

    public void onChatReceived(ClientChatReceivedEvent event) {
        if (!NicknameModule.active()) {
            return;
        }
        Component message = event.getMessage();
        Component replaced = NicknameModule.rewrite(message);
        if (replaced != message) {
            event.setMessage(replaced);
        }
    }

    private static void scaleMoveVector(ClientInput input, float factor) {
        if (MOVE_VECTOR == null) {
            return;
        }
        try {
            Vec2 vector = input.getMoveVector();
            if (vector == null || vector.lengthSquared() == 0.0f) {
                return;
            }
            MOVE_VECTOR.set(input, vector.scale(factor));
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void handlePlayerTick(PlayerPhaseContext event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.player != mc.player) {
            return;
        }
        if (Module.skipTicks > 0 || isSkipping) {
            if (event.phase == PlayerPhaseContext.Phase.START) {
                if (Module.skipTicks > 0) {
                    --Module.skipTicks;
                    isSkipping = true;
                    skipX = mc.player.getX();
                    skipY = mc.player.getY();
                    skipZ = mc.player.getZ();
                    skipMX = mc.player.getDeltaMovement().x;
                    skipMY = mc.player.getDeltaMovement().y;
                    skipMZ = mc.player.getDeltaMovement().z;
                    try {
                        Field tickCountField = null;
                        for (Field f : Entity.class.getDeclaredFields()) {
                            if (f.getType() != Integer.TYPE || !f.getName().equals("tickCount") && !f.getName().equals("hashCode")) continue;
                            tickCountField = f;
                            break;
                        }
                        if (tickCountField != null) {
                            tickCountField.setAccessible(true);
                            int current = tickCountField.getInt(mc.player);
                            tickCountField.setInt(mc.player, current - 1);
                        }
                    }
                    catch (Exception exception) {}
                }
            } else if (event.phase == PlayerPhaseContext.Phase.END && isSkipping) {
                mc.player.setPos(skipX, skipY, skipZ);
                mc.player.xo = skipX;
                mc.player.yo = skipY;
                mc.player.zo = skipZ;
                mc.player.setDeltaMovement(skipMX, skipMY, skipMZ);
                isSkipping = false;
            }
            return;
        }
        if (event.phase == PlayerPhaseContext.Phase.START) {
            if (this.restoreVelocity && this.savedVelocity != null) {
                mc.player.setSprinting(lastSprint);
                mc.player.setDeltaMovement(this.savedVelocity);
                this.restoreVelocity = false;
            }
            RotationManager.onPlayerTickStart();
            ModuleManager.onPlayerTick(event);
            return;
        }
        if (event.phase == PlayerPhaseContext.Phase.END) {
            lastSprint = mc.player.isSprinting();
            RotationManager.onPlayerTickEnd();
            ModuleManager.onPlayerTick(event);
        }
    }

    public static void sendWithoutEvent(Packet<?> packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.getConnection().getConnection() == null) {
            return;
        }
        bypassPacketEvent = true;
        mc.getConnection().getConnection().send(packet);
        bypassPacketEvent = false;
    }

    private static Field resolveMoveVector() {
        try {
            Field field = ClientInput.class.getDeclaredField("moveVector");
            field.setAccessible(true);
            return field;
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    public static class AttackSlowdownEvent
    extends Event
    implements ICancellableEvent {
    }

    public static class SlowdownEvent
    extends Event
    implements ICancellableEvent {
        private boolean usingItem;

        public SlowdownEvent(boolean usingItem) {
            this.usingItem = usingItem;
        }

        public boolean isUsingItem() {
            return this.usingItem;
        }

        public void setUsingItem(boolean usingItem) {
            this.usingItem = usingItem;
        }
    }

    public static class UseItemEvent
    extends Event
    implements ICancellableEvent {
        private final InteractionHand hand;
        private final ItemStack stack;

        public UseItemEvent(InteractionHand hand, ItemStack stack) {
            this.hand = hand;
            this.stack = stack;
        }

        public ItemStack getStack() {
            return this.stack;
        }

        public InteractionHand getHand() {
            return this.hand;
        }
    }
}

