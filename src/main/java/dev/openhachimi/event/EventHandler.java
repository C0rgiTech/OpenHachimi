/*
 * Decompiled with CFR.
 */
package dev.openhachimi.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import net.neoforged.bus.api.EventPriority;

@Retention(value=RetentionPolicy.SOURCE)
@Target(value={ElementType.METHOD})
public @interface EventHandler {
    public EventPriority priority() default EventPriority.NORMAL;

    public boolean receiveCancelled() default false;
}

