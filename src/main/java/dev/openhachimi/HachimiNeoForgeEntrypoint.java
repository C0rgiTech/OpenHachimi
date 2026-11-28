package dev.openhachimi;

import dev.openhachimi.config.ConfigLoadManager;
import dev.openhachimi.config.FontManager;
import dev.openhachimi.event.EventRegistrar;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.utils.render.shader.SdfShapeRenderer;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;


@Mod(value = HachimiNeoForgeEntrypoint.MOD_ID, dist = Dist.CLIENT)
public final class HachimiNeoForgeEntrypoint {
    public static final String MOD_ID = "hachimi";

    public HachimiNeoForgeEntrypoint(IEventBus modEventBus) {
        modEventBus.addListener(FMLClientSetupEvent.class, this::onClientSetup);
        modEventBus.addListener(RegisterRenderPipelinesEvent.class, event -> event.registerPipeline(SdfShapeRenderer.PIPELINE));
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(this::initializeClient);
    }

    private void initializeClient() {
        try {
            FontManager.init();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
        try {
            dev.openhachimi.utils.render.font.FontManager.init();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
        try {
            ModuleManager.init();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
        try {
            ConfigLoadManager.init();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
        try {
            EventRegistrar.register();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
    }
}
