// SPDX-License-Identifier: GPL-3.0-only
// Native adaptation of Spectre 26.2 SchematicPreview placement controls by 4ldenz.
package dev.donut.client.spectrebuilder;

import dev.donut.client.autobuild.AutoBuilderController;
import dev.donut.client.autobuild.PlacementTransform;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import com.mojang.blaze3d.platform.InputConstants;

/** Aim at terrain, R rotates, Page Up/Down raises/lowers, Enter anchors. No world writes. */
public final class BuilderPlacement {
    private static boolean placing,hasTarget;
    private static int height;
    private static ClientLevel world;
    private static final ArrayDeque<Integer> keys=new ArrayDeque<>();
    private BuilderPlacement() { }
    public static boolean placing(){return placing;}
    public static void begin(Minecraft mc){
        if(mc.level==null||mc.player==null||AutoBuilderController.get().schematic()==null)return;
        AutoBuilderController.get().cancel();world=mc.level;placing=true;hasTarget=false;height=0;keys.clear();
        AutoBuilderController.get().setPreviewVisible(true);mc.gui.setScreen(null);
    }
    public static void stop(){placing=false;hasTarget=false;world=null;keys.clear();}
    /** Queue press events so a complete press/release between ticks is retained. */
    public static boolean key(Minecraft mc,int key,int action){
        if(!placing||mc.gui.screen()!=null)return false;
        if(key!=InputConstants.KEY_R&&key!=InputConstants.KEY_PAGEUP&&key!=InputConstants.KEY_PAGEDOWN&&key!=InputConstants.KEY_RETURN&&key!=InputConstants.KEY_ESCAPE)return false;
        if(action==InputConstants.RELEASE)return false; // Let vanilla clear a mapping that was held before placement began.
        if(action==InputConstants.PRESS){
            if(key==InputConstants.KEY_ESCAPE){stop();AutoBuilderController.get().setPreviewVisible(false);}
            else keys.add(key);
        }
        return true;
    }
    public static void tick(Minecraft mc){
        if(!placing)return;
        var builder=AutoBuilderController.get();
        if(mc.level!=world||mc.player==null||mc.gui.screen()!=null||builder.schematic()==null){stop();return;}
        var transform=builder.transform();int turns=transform.quarterTurns();
        boolean confirm=false;
        while(!keys.isEmpty())switch(keys.removeFirst()){
            case InputConstants.KEY_R -> turns++;
            case InputConstants.KEY_PAGEUP -> height++;
            case InputConstants.KEY_PAGEDOWN -> height--;
            case InputConstants.KEY_RETURN -> confirm=true;
            default -> { }
        }
        height=Math.clamp(height,-256,256);
        var eye=mc.player.getEyePosition();
        var hit=mc.level.clip(new ClipContext(eye,eye.add(mc.player.getLookAngle().scale(96)),ClipContext.Block.OUTLINE,ClipContext.Fluid.ANY,mc.player));
        hasTarget=hit.getType()==HitResult.Type.BLOCK;
        if(hasTarget)builder.setTransform(new PlacementTransform(hit.getBlockPos().relative(hit.getDirection()).above(height),turns,transform.mirrorX()));
        else if(turns!=transform.quarterTurns())builder.setTransform(new PlacementTransform(transform.origin(),turns,transform.mirrorX()));
        if(confirm&&hasTarget)stop();
    }
    public static String hint(){return hasTarget?"R rotates / Page Up or Down raises / Enter confirms":"Aim at terrain / Esc cancels placement";}
}
