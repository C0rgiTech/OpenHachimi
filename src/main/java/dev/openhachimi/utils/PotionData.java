/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils;

import dev.openhachimi.utils.TargetHelper;
import java.awt.Color;
import java.util.Collections;
import java.util.HashSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;

public class PotionData
extends TargetHelper {
    public PotionData() {
        super(new HashSet<Class<? extends Entity>>(Collections.singleton(AbstractThrownPotion.class)), new Color(255, 66, 249));
    }

    @Override
    public float getGravity() {
        return 0.05f;
    }
}

