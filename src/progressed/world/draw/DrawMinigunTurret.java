package progressed.world.draw;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.struct.Seq;
import arc.util.Tmp;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.world.Block;
import mindustry.world.blocks.defense.turrets.Turret;
import mindustry.world.blocks.defense.turrets.Turret.TurretBuild;
import mindustry.world.draw.DrawTurret;
import progressed.world.blocks.defence.turret.MinigunTurretRewrite.MinigunTurretRewriteBuild;

public class DrawMinigunTurret extends DrawTurret{
    public float barX, barY, barStroke, barLength;
    public float sideMag = 1.5f, forwardMag = 0.75f;
    public float barrelAngle = 180f;
    
    TextureRegion barrel, barrelOutline, barrelHeat;

    @Override
    public void getRegionsToOutline(Block block, Seq<TextureRegion> out){
        super.getRegionsToOutline(block, out);
        out.add(barrel);
    }

    @Override
    public void load(Block block){
        super.load(block);

        barrel = Core.atlas.find(block.name + "-barrel");
        barrelHeat = Core.atlas.find(block.name + "-barrel-heat");
        barrelOutline = Core.atlas.find(block.name + "-barrel-outline");
    }

    @Override
    public void drawTurret(Turret block, TurretBuild build){
        if(!(build instanceof MinigunTurretRewriteBuild mBuild)) return;

        Vec2 v = Tmp.v1;

        Draw.z(Layer.turret- 0.01f);
        Draw.rect(outline, build.x + mBuild.recoilOffset.x, build.y + mBuild.recoilOffset.y, build.drawrot());
        float spacing = 360f / block.recoils;
        float angle = mBuild.progress() * spacing + barrelAngle;
        for(int i = 0; i < block.recoils; i++){
            float a = angle - i * spacing;
            Draw.z(Layer.turret - 0.01f);
            v.trns(mBuild.rotation - 90f, sideMag * Mathf.cosDeg(a), forwardMag * Mathf.sinDeg(a)).add(mBuild.recoilOffset);
            Draw.rect(barrelOutline, mBuild.x + v.x, mBuild.y + v.y, mBuild.drawrot());
            Draw.z(Layer.turret - 0.005f - Mathf.sinDeg(a) / 1000f);
            Draw.rect(barrel, mBuild.x + v.x, mBuild.y + v.y, mBuild.drawrot());
            float bHeat = mBuild.currHeats[(i + mBuild.totalSpins) % block.recoils];
            if(bHeat > 0.001f){
                Drawf.additive(barrelHeat, block.heatColor.write(Tmp.c1).a(bHeat), mBuild.x + v.x, mBuild.y + v.y, mBuild.drawrot(), Draw.z());
            }
        }

        Draw.z(Layer.turret);
        super.drawTurret(block, build);

        if(mBuild.warmup() > 0.0001f){
            Draw.color(mBuild.barColor());
            Lines.stroke(barStroke);
            for(int i = 0; i < 2; i++){
                v.trns(mBuild.drawrot(), barX * Mathf.signs[i], barY).add(mBuild.recoilOffset);
                Lines.lineAngle(mBuild.x + v.x, mBuild.y + v.y, mBuild.rotation, barLength * Mathf.clamp(mBuild.warmup()), false);
            }
        }
    }
}
