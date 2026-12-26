package progressed.world.blocks.defence.turret;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.ui.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;
import progressed.util.*;

import static mindustry.Vars.*;

public class MinigunTurret extends ItemTurret{
    public float minReload = 5f;
    public float shootCooldownSpeed = 0.0125f;
    public float logicSpeedScl = 0.25f; // TODO: Reimpl or remove?

    public MinigunTurret(String name){
        super(name);
        shootWarmupSpeed = 1f / (10f * 60f); // Realllly slow
        reload = 10f * 60f;
        minWarmup = 0.01f;
    }

    @Override
    public void setStats(){
        super.setStats();

        stats.remove(Stat.reload);
        float minValue = 60f / minReload * shoot.shots;
        float maxValue = 60f / reload * shoot.shots;
        stats.add(Stat.reload, PMUtls.stringsFixed(minValue) + " - " + PMUtls.stringsFixed(maxValue) + StatUnit.perSecond.localized());
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("pm-minigun-speed", (MinigunTurretBuild entity) -> new Bar(
            () -> Core.bundle.format("bar.pm-minigun-speed", PMUtls.stringsFixed(entity.warmup() * 100f)),
            entity::barColor,
            entity::warmup
        ));
    }

    public class MinigunTurretBuild extends ItemTurretBuild{
        public int totalSpins = 0;
        public @Nullable float[] currHeats;

        float lastRangeChange; // bruh

        public Color barColor(){
            return shootWarmup > minWarmup ? team.color : team.palette[2];
        }

        public float reloadTime(){
            return Mathf.lerp(reload, minReload, shootWarmup);
        }

        @Override
        public void updateTile(){
            if(!validateTarget()) target = null;
            isShooting = alwaysShooting || (unit.controller() instanceof Player ? unit.isShooting() : logicControlled() ? logicShooting : target != null);

            if(unit.isPlayer()){ //there's no reason to update this when a player isn't controlling it
                unit.ammo(getAmmoFraction());
            }

            if(soundLoop != null){
                soundLoop.update(x, y, shouldActiveSound(), activeSoundVolume());
            }

            boolean shouldWarmp = (isShooting && canConsume()) || charging();
            float warmupTarget = shouldWarmp ? (!isControlled() && logicControlled() && logicShooting ? logicSpeedScl : 1f) : 0f;
            float warmupSpeed = shouldWarmp ? shootWarmupSpeed : shootCooldownSpeed;
            if(warmupTarget > 0 && !controlled()){
                warmupHold = 1f;
            }
            if(warmupHold > 0f){
                warmupHold -= Time.delta / warmupMaintainTime;
                warmupTarget = 1f;
            }

            if(linearWarmup){
                shootWarmup = Mathf.approachDelta(shootWarmup, warmupTarget, warmupSpeed * (warmupTarget > 0 ? efficiency : 1f));
            }else{
                shootWarmup = Mathf.lerpDelta(shootWarmup, warmupTarget, warmupSpeed * (warmupTarget > 0 ? efficiency : 1f));
            }

            wasShooting = false;

            curRecoil = Mathf.approachDelta(curRecoil, 0, 1 / recoilTime);
            if(recoils > 0){
                if(curRecoils == null) curRecoils = new float[recoils];
                for(int i = 0; i < recoils; i++){
                    curRecoils[i] = Mathf.approachDelta(curRecoils[i], 0, 1 / recoilTime);
                }
                if(currHeats == null) currHeats = new float[recoils];
                for(int i = 0; i < recoils; i++){
                    currHeats[i] = Mathf.approachDelta(currHeats[i], 0, 1 / cooldownTime);
                }
            }
            heat = Mathf.approachDelta(heat, 0, 1 / cooldownTime);
            charge = charging() ? Mathf.approachDelta(charge, 1, 1 / shoot.firstShotDelay) : 0;

            unit.tile(this);
            unit.rotation(rotation);
            unit.team(team);
            recoilOffset.trns(rotation, -Mathf.pow(curRecoil, recoilPow) * recoil);

            if(logicControlTime > 0){
                logicControlTime -= Time.delta;
            }

            if(heatRequirement > 0){
                heatReq = calculateHeat(sideHeat);
            }

            if(rotate){
                //sync underlying rotation; 0-3 rotation is a shadowed field
                ((Building)this).rotation = Mathf.mod(Mathf.round(rotation / 90f), 4);
            }

            handleReload();

            if(state.rules.fog){
                float newRange = hasAmmo() ? peekAmmo().rangeChange : 0f;
                if(newRange != lastRangeChange){
                    lastRangeChange = newRange;
                    fogControl.forceUpdate(team, this);
                }
            }

            if(activationTimer > 0){
                activationTimer -= Time.delta;
                return;
            }

            if(hasAmmo()){
                if(Float.isNaN(reloadCounter)) reloadCounter = 0;

                if(timer(timerTarget, target != null ? newTargetInterval : targetInterval)){
                    findTarget();
                }

                if(validateTarget()){
                    boolean canShoot;

                    if(controlled()){ //player behavior
                        targetPos.set(unit.aimX(), unit.aimY());
                        canShoot = unit.isShooting();
                    }else if(logicControlled()){ //logic behavior
                        canShoot = logicShooting;
                    }else{ //default AI behavior
                        targetPosition(target);

                        if(Float.isNaN(rotation)) rotation = 0;
                        canShoot = within(target, range() + (target instanceof Sized hb ? hb.hitSize()/1.9f : 0f));
                    }

                    if(!controlled()){
                        unit.aimX(targetPos.x);
                        unit.aimY(targetPos.y);
                    }

                    float targetRot = angleTo(targetPos);

                    if(shouldTurn()){
                        turnToTarget(targetRot);
                    }

                    if(!alwaysShooting && Angles.angleDist(rotation, targetRot) < shootCone && canShoot){
                        wasShooting = true;
                    }
                }else{
                    target = null;
                }

                if(alwaysShooting){
                    wasShooting = true;
                }
            }

            updateShooting();
        }

        @Override
        protected void handleReload(){
            if(shootWarmup >= minWarmup)
                super.handleReload();
        }

        @Override
        protected float baseReloadSpeed() {
            return !enabled ? 1f : super.baseReloadSpeed();
        }

        @Override
        protected void updateShooting(){
            if(reloadCounter >= reloadTime() && !charging()){
                if(shootWarmup >= minWarmup && wasShooting){
                    BulletType type = peekAmmo();
                    shoot(type);
                }
                reloadCounter %= reloadTime();
                totalSpins++;
            }
        }

        @Override
        public float progress(){
            return Mathf.clamp(reloadCounter / reloadTime());
        }

        @Override
        protected void bullet(BulletType type, float xOffset, float yOffset, float angleOffset, Mover mover){
            queuedBullets --;

            if(dead || (!consumeAmmoOnce && !hasAmmo())) return;

            float
                xSpread = Mathf.range(xRand),
                bulletX = x + Angles.trnsx(rotation - 90, shootX + xOffset + xSpread, shootY + yOffset),
                bulletY = y + Angles.trnsy(rotation - 90, shootX + xOffset + xSpread, shootY + yOffset),
                shootAngle = rotation + angleOffset + Mathf.range(inaccuracy + type.inaccuracy);

            float baseLife = (1f - lifeRnd) + Mathf.random(lifeRnd) + extraLife,
                lifeScl = type.scaleLife ? Mathf.clamp((baseLife + scaleLifetimeOffset) * Mathf.dst(bulletX, bulletY, targetPos.x, targetPos.y) / type.range, minRange() / type.range, range() / type.range) : baseLife;

            //TODO aimX / aimY for multi shot turrets?
            handleBullet(type.create(this, team, bulletX, bulletY, shootAngle, -1f, (1f - velocityRnd) + Mathf.random(velocityRnd) + extraVelocity, lifeScl, null, mover, targetPos.x, targetPos.y), xOffset, yOffset, shootAngle - rotation);

            (shootEffect == null ? type.shootEffect : shootEffect).at(bulletX, bulletY, rotation + angleOffset, type.hitColor);
            (smokeEffect == null ? type.smokeEffect : smokeEffect).at(bulletX, bulletY, rotation + angleOffset, type.hitColor);
            (type.shootSound != Sounds.none ? type.shootSound : shootSound).at(bulletX, bulletY, Mathf.random(soundPitchMin, soundPitchMax), shootSoundVolume);

            ammoUseEffect.at(
                x - Angles.trnsx(rotation, ammoEjectBack),
                y - Angles.trnsy(rotation, ammoEjectBack),
                rotation * Mathf.sign(xOffset)
            );

            if(shake > 0){
                Effect.shake(shake, shake, this);
            }

            curRecoil = 1f;
            if(recoils > 0){
                curRecoils[totalSpins % recoils] = 1f;
                currHeats[totalSpins % recoils] = 1f; // I can't believe I have to copy an entire method for a 2 line change.
            }
            heat = 1f;
            totalShots++;

            if(!consumeAmmoOnce){
                useAmmo();
            }
        }
    }
}
