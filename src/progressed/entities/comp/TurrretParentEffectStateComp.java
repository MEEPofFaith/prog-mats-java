package progressed.entities.comp;

import arc.graphics.*;
import ent.anno.Annotations.*;
import mindustry.entities.*;
import mindustry.gen.*;
import progressed.gen.*;

@EntityComponent()
@EntityDef(value = {TurretParentEffectStatec.class, EffectStatec.class, Childc.class}, pooled = true, serialize = false)
abstract class TurretParentEffectStateComp implements Posc, Drawc, Timedc, Rotc, BuildChildc, EffectStatec{
    @Import float time, lifetime, rotation, x, y;
    @Import int id;

    @Import Color color;
    @Import Effect effect;
    @Import Object data;

    @Override
    public void draw(){
        lifetime = effect.render(id, color, time, lifetime, rotation, x, y, data);
    }

    @Replace(value = 69)
    public float clipSize(){
        return effect.clip;
    }
}
