package progressed.ai;

import arc.math.geom.*;
import mindustry.ai.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import progressed.world.blocks.production.UnitMinerDepot.*;

import static mindustry.Vars.*;

public class DepotMinerAI extends AIController{
    protected final Vec2 targetPos = new Vec2(), vecOut = new Vec2(), vecMovePos = new Vec2();
    protected static final boolean[] noFound = {false};

    public boolean mining = true;
    public Tile targetTile;

    @Override
    public void updateMovement(){
        if(!unit.canMine()) return;

        if(unit.mineTile != null && !unit.mineTile.within(unit, unit.type.mineRange)){
            unit.mineTile(null);
        }

        UnitMinerDepotBuild home = home();
        if(mining){
            if(targetItem() == null || //No targetted item
                home.oreTiles.get(targetItem()) == null || //No ore target tile
                unit.stack.amount >= unit.type.itemCapacity ||
                (targetItem() != null && !unit.acceptsItem(targetItem())) || //Inventory full
                home.acceptStack(targetItem(), 1, unit) == 0 //Depot is full
            ){
                mining = false;
            }else{
                //(When target not manually set) Closer ore was passed on the way to the original target, save it as new closer target.
                if(!home.targetSet && timer.get(timerTarget, 40)){
                    Tile ore = indexer.findClosestOre(unit, targetItem());
                    if(ore != targetTile && unit.within(ore.worldx(), ore.worldy(), unit.type.mineRange)){
                        home.oreTiles.put(targetItem(), ore);
                    }
                }

                if(targetTile != home.oreTiles.get(targetItem())){
                    targetTile = home.oreTiles.get(targetItem());
                    targetPos.set(targetTile.worldx(), targetTile.worldy());
                }

                if(unit.within(targetTile, unit.type.mineRange)){
                    unit.mineTile = targetTile;
                }
            }
        }else{
            unit.mineTile = null;

            if(unit.stack.amount == 0 && targetItem() != null){
                mining = true;
                return;
            }

            if(targetTile != home.tile){
                targetTile = home.tile;
                targetPos.set(home);
            }

            if(unit.within(home, unit.type.range)){
                if(home.acceptStack(unit.stack.item, unit.stack.amount, unit) > 0){
                    Call.transferItemTo(unit, unit.stack.item, unit.stack.amount, unit.x, unit.y, home);
                }

                unit.clearItem();
                mining = true;
            }
        }
        move();
        faceMovement();
        if(!unit.moving() && unit.mineTile != null) unit.lookAt(unit.mineTile);
    }

    public void move(){
        if(unit.type.flying){ //Unit flies, no need for pathfinding
            moveTo(targetPos, mining ? unit.type.mineRange / 2f : 0, 20f);
        }else{
            vecOut.set(targetPos);

            ControlPathfinder.PathfindResult result = controlPath.getPathPosition(unit, vecMovePos, targetPos);
            if(result.move){
                moveTo(vecOut, mining && unit.within(targetPos, unit.type.mineRange / 2) ? unit.type.mineRange : 0.5f, 8f);
            }
        }
    }

    public UnitMinerDepotBuild home(){
        return (UnitMinerDepotBuild)((BuildingTetherc)unit).building();
    }

    public Item targetItem(){
        return home().targetItem;
    }
}
