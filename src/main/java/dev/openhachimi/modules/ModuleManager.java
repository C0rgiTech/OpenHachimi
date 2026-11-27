/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.event.EventRegistrar;
import dev.openhachimi.event.ModuleEventBus;
import dev.openhachimi.hud.DraggedHUDManager;
import dev.openhachimi.modules.AimassistModule;
import dev.openhachimi.modules.AntibotModule;
import dev.openhachimi.modules.AntinickModule;
import dev.openhachimi.modules.AntistaffModule;
import dev.openhachimi.modules.ArraylistModule;
import dev.openhachimi.modules.AutoclickerModule;
import dev.openhachimi.modules.AutorodModule;
import dev.openhachimi.modules.AutosprintModule;
import dev.openhachimi.modules.AutotoolsModule;
import dev.openhachimi.modules.ChatoverlayModule;
import dev.openhachimi.modules.ChestespModule;
import dev.openhachimi.modules.CheststealerModule;
import dev.openhachimi.modules.ClickguiModule;
import dev.openhachimi.modules.DisablebossbarModule;
import dev.openhachimi.modules.EagleModule;
import dev.openhachimi.modules.EspModule;
import dev.openhachimi.modules.FakelagModule;
import dev.openhachimi.modules.FastplaceModule;
import dev.openhachimi.modules.FriendModule;
import dev.openhachimi.modules.HealthbypassModule;
import dev.openhachimi.modules.InvmanagerModule;
import dev.openhachimi.modules.JumpresetModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.NametagsModule;
import dev.openhachimi.modules.NicknameModule;
import dev.openhachimi.modules.NofovModule;
import dev.openhachimi.modules.NojumpdelayModule;
import dev.openhachimi.modules.NoslowModule;
import dev.openhachimi.modules.NotificationModule;
import dev.openhachimi.modules.OBSBypassModule;
import dev.openhachimi.modules.PotionHudModule;
import dev.openhachimi.modules.ProjaimModule;
import dev.openhachimi.modules.ProjectileModule;
import dev.openhachimi.modules.ScoreboardhudModule;
import dev.openhachimi.modules.TargethudModule;
import dev.openhachimi.modules.TeamsModule;
import dev.openhachimi.modules.WatermarkModule;
import dev.openhachimi.render.ClickGuiScreen;
import dev.openhachimi.utils.ClickGUIRenderHelper;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import dev.openhachimi.utils.render.MsaaOverlayCapture;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.rotation.RotationManager;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.network.protocol.Packet;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

public class ModuleManager {
    public static List<Module> modules = new CopyOnWriteArrayList<Module>();
    public static RenderLevelStageEvent lastRenderEvent;
    private static volatile boolean initialized;

    public static Module getModule(String name) {
        for (Module m : modules) {
            if (!m.name.equalsIgnoreCase(name)) continue;
            return m;
        }
        return null;
    }

    public static <T extends Module> T getModule(Class<T> clazz) {
        for (Module m : modules) {
            if (!clazz.isInstance(m)) continue;
            return (T)((Module)clazz.cast(m));
        }
        return null;
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        ModuleManager.addEnabled(new AimassistModule());
        modules.add(new ProjaimModule());
        ModuleManager.addEnabled(new AutoclickerModule());
        ModuleManager.addEnabled(new JumpresetModule());
        ModuleManager.addEnabled(new AutotoolsModule());
        ModuleManager.addEnabled(new EagleModule());
        ModuleManager.addEnabled(new FastplaceModule());
        modules.add(new CheststealerModule());
        modules.add(new InvmanagerModule());
        modules.add(new AutosprintModule());
        modules.add(new NojumpdelayModule());
        modules.add(new AntibotModule());
        modules.add(new TeamsModule());
        modules.add(new AutorodModule());
        modules.add(new HealthbypassModule());
        modules.add(new AntinickModule());
        modules.add(new FakelagModule());
        modules.add(new FriendModule());
        modules.add(new AntistaffModule());
        modules.add(new NotificationModule());
        modules.add(new WatermarkModule());
        modules.add(new EspModule());
        modules.add(new NametagsModule());
        modules.add(new NicknameModule());
        modules.add(new DisablebossbarModule());
        modules.add(new NofovModule());
        ModuleManager.addEnabled(new ScoreboardhudModule());
        modules.add(new ProjectileModule());
        modules.add(new ArraylistModule());
        modules.add(new ChatoverlayModule());
        modules.add(new ChestespModule());
        modules.add(new PotionHudModule());
        modules.add(new TargethudModule());
        modules.add(new ClickguiModule());
        modules.add(new OBSBypassModule());
        for (Module module : modules) {
            if (module.values.contains(module.invisible)) continue;
            module.values.add(module.invisible);
        }
    }

    public static void onPreTick() {
        RotationManager.beginTick();
        for (ModuleEventBus.Entry<ModuleEventBus.TickHandler> e : ModuleEventBus.PRE_TICK) {
            if (!(e.owner instanceof NoslowModule) || !e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.TickHandler)e.handler).onEvent());
        }
        for (ModuleEventBus.Entry<ModuleEventBus.TickHandler> e : ModuleEventBus.PRE_TICK) {
            if (e.owner instanceof NoslowModule || !e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.TickHandler)e.handler).onEvent());
        }
        RotationManager.afterModules();
    }

    private static void addEnabled(Module config) {
        modules.add(config);
        if (!config.enabled) {
            config.toggle();
        }
    }

    public static void onRender3D() {
        OBSBypassModule obs3d = OBSBypassModule.instance();
        if (obs3d != null && obs3d.suppress3d()) {
            return;
        }
        for (ModuleEventBus.Entry<ModuleEventBus.Render3DHandler> e : ModuleEventBus.RENDER_3D) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.Render3DHandler)e.handler).onEvent());
        }
    }

    public static void onUseItem(EventRegistrar.UseItemEvent event) {
        for (ModuleEventBus.Entry<ModuleEventBus.UseItemHandler> e : ModuleEventBus.USE_ITEM) {
            if (!(e.owner instanceof NoslowModule) || !e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.UseItemHandler)e.handler).onEvent(event));
        }
        for (ModuleEventBus.Entry<ModuleEventBus.UseItemHandler> e : ModuleEventBus.USE_ITEM) {
            if (e.owner instanceof NoslowModule || !e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.UseItemHandler)e.handler).onEvent(event));
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void onRender2D(GuiGraphics g, float partialTick) {
        boolean guiOpen;
        Minecraft mc = Minecraft.getInstance();
        OBSBypassModule obs = OBSBypassModule.instance();
        boolean diverting = obs != null && obs.diverting();
        boolean bl = guiOpen = mc != null && mc.screen instanceof ClickGuiScreen;
        if (guiOpen && diverting) {
            return;
        }
        DraggedHUDManager.begin();
        boolean divert = false;
        if (diverting) {
            try {
                divert = MsaaOverlayCapture.get().prepare();
            }
            catch (Throwable t) {
                divert = false;
            }
        }
        if (divert) {
            try {
                MsaaOverlayCapture.get().begin();
                ModuleManager.renderStack(g, partialTick);
            }
            catch (Throwable throwable) {
            }
            finally {
                try {
                    MsaaOverlayCapture.get().end();
                }
                catch (Throwable throwable) {}
            }
        } else {
            if (obs != null) {
                try {
                    MsaaOverlayCapture.get().ensureClosed();
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
            ModuleManager.renderStack(g, partialTick);
        }
        DraggedHUDManager.commitForFrame();
    }

    public static void onSlowdown(EventRegistrar.SlowdownEvent event) {
        for (ModuleEventBus.Entry<ModuleEventBus.SlowdownHandler> e : ModuleEventBus.SLOWDOWN) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.SlowdownHandler)e.handler).onEvent(event));
        }
    }

    private static void safeInvoke(Module module, Runnable action) {
        try {
            action.run();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static void onTick() {
        for (ModuleEventBus.Entry<ModuleEventBus.TickHandler> e : ModuleEventBus.TICK) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.TickHandler)e.handler).onEvent());
        }
        RotationManager.onPostTick();
    }

    public static void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (!(event.getScreen() instanceof ChatScreen)) {
            return;
        }
        for (Module m : modules) {
            if (!(m instanceof ChatoverlayModule)) continue;
            ChatoverlayModule overlay = (ChatoverlayModule)m;
            if (!overlay.enabled) continue;
            ModuleManager.safeInvoke(m, () -> overlay.onScroll(event.getScrollDeltaY()));
        }
    }

    public static void onAttackSlowdown(EventRegistrar.AttackSlowdownEvent event) {
        for (ModuleEventBus.Entry<ModuleEventBus.AttackSlowdownHandler> e : ModuleEventBus.ATTACK_SLOWDOWN) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.AttackSlowdownHandler)e.handler).onEvent(event));
        }
    }

    public static boolean onScreenRenderPre(ScreenEvent.Render.Pre event) {
        for (Module m : modules) {
            if (!(m instanceof ChatoverlayModule)) continue;
            ChatoverlayModule overlay = (ChatoverlayModule)m;
            if (!overlay.enabled || !overlay.suppressesVanillaScreen() || !(event.getScreen() instanceof ChatScreen)) continue;
            return true;
        }
        return false;
    }

    public static void onPlayerTick(PlayerPhaseContext event) {
        for (ModuleEventBus.Entry<ModuleEventBus.PlayerTickHandler> e : ModuleEventBus.PLAYER_TICK) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.PlayerTickHandler)e.handler).onEvent(event));
        }
    }

    public static void addUnenablable(Module config) {
        config.canBeEnabled = false;
        config.enabled = false;
        modules.add(config);
    }

    public static boolean onOutgoingPacket(Packet<?> packet) {
        Object result = ModuleManager.transformOutgoingPacket(packet);
        return result == null;
    }

    public static boolean onIncomingPacket(Packet<?> packet) {
        RotationManager.onIncomingPacket(packet);
        for (ModuleEventBus.Entry<ModuleEventBus.PacketHandler> e : ModuleEventBus.INCOMING) {
            if (!e.owner.enabled || !((ModuleEventBus.PacketHandler)e.handler).onEvent(packet)) continue;
            return true;
        }
        return false;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean renderOverlayComposite(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean prepared;
        MsaaOverlayCapture ov = MsaaOverlayCapture.get();
        try {
            prepared = ov.prepare();
        }
        catch (Throwable t) {
            prepared = false;
        }
        if (!prepared) {
            return false;
        }
        DraggedHUDManager.begin();
        RenderContext.begin(g);
        try {
            ov.begin();
            ModuleManager.renderStack(g, partialTick);
            ClickGUIRenderHelper.onRender2D(g, mouseX, mouseY);
        }
        catch (Throwable throwable) {
        }
        finally {
            try {
                ov.end();
            }
            catch (Throwable throwable) {}
            RenderContext.end();
            DraggedHUDManager.commitForFrame();
        }
        return true;
    }

    public static void renderStack(GuiGraphics g, float partialTick) {
        for (ModuleEventBus.Entry<ModuleEventBus.Render2DHandler> e : ModuleEventBus.RENDER_2D) {
            if (!e.owner.enabled && !e.owner.shouldRender2DWhenDisabled()) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.Render2DHandler)e.handler).onEvent(g, partialTick));
        }
        Minecraft mc = Minecraft.getInstance();
        for (Module m : modules) {
            if (!(m instanceof ChatoverlayModule)) continue;
            ChatoverlayModule overlay = (ChatoverlayModule)m;
            if (!overlay.enabled) continue;
            ModuleManager.safeInvoke(m, () -> overlay.render(mc, g));
        }
    }

    public static void onAttackEntity(AttackEntityEvent event) {
        for (ModuleEventBus.Entry<ModuleEventBus.AttackEntityHandler> e : ModuleEventBus.ATTACK_ENTITY) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.AttackEntityHandler)e.handler).onEvent(event));
        }
    }

    public static void onWorldChange() {
        for (ModuleEventBus.Entry<ModuleEventBus.WorldHandler> e : ModuleEventBus.WORLD_CHANGE) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.WorldHandler)e.handler).onEvent());
        }
    }

    public static Object transformOutgoingPacket(Object packet) {
        Object transformed = RotationManager.transformOutgoing(packet);
        if (transformed == null) {
            return null;
        }
        if (!(transformed instanceof Packet)) {
            return transformed;
        }
        Packet p = (Packet)transformed;
        for (ModuleEventBus.Entry<ModuleEventBus.PacketHandler> e : ModuleEventBus.OUTGOING) {
            if (!e.owner.enabled || !((ModuleEventBus.PacketHandler)e.handler).onEvent(p)) continue;
            return null;
        }
        return transformed;
    }

    public static void onMovementInput(ClientInput input) {
        for (ModuleEventBus.Entry<ModuleEventBus.MovementHandler> e : ModuleEventBus.MOVEMENT_INPUT) {
            if (!e.owner.enabled) continue;
            ModuleManager.safeInvoke(e.owner, () -> ((ModuleEventBus.MovementHandler)e.handler).onEvent(input));
        }
    }
}

