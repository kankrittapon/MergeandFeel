import { world, system, Entity } from "@minecraft/server";
import { Config } from "./config";

const STACK_PROP = "mergefeel:count";

export class MobStacker {
    static init() {
        if (!Config.MobStacking.enabled) return;

        // Periodic Scan
        system.runInterval(() => {
            this.scanAndMerge();
        }, Config.MobStacking.scanInterval);

        // Death Event (Unstacking)
        world.afterEvents.entityDie.subscribe((event) => {
            this.onEntityDie(event);
        });
    }

    static scanAndMerge() {
        const processedIds = new Set();

        // Iterate over connected players
        for (const player of world.getAllPlayers()) {
            const dim = player.dimension;
            // Radius query to find nearby entities
            const options = {
                location: player.location,
                maxDistance: Config.MobStacking.radius,
                excludeFamilies: ["player", "inanimate", "item"]
            };

            const entities = dim.getEntities(options);

            // Filter out entities already processed in this tick (by another player's scan)
            const uniqueEntities = [];
            for (const e of entities) {
                if (!processedIds.has(e.id)) {
                    uniqueEntities.push(e);
                    processedIds.add(e.id);
                }
            }

            this.processMerge(uniqueEntities);
        }
    }

    static processMerge(entities) {
        // Simple greedy merge
        for (let i = 0; i < entities.length; i++) {
            const a = entities[i];
            if (!a.isValid() || this.isExcluded(a)) continue;

            const aCount = this.getStackSize(a);
            if (aCount >= Config.MobStacking.maxStack) continue;

            for (let j = i + 1; j < entities.length; j++) {
                const b = entities[j];
                if (!b.isValid() || this.isExcluded(b)) continue;

                // Basic type check
                if (a.typeId === b.typeId) {
                    // Check strict distance for merging
                    if (this.distance(a.location, b.location) > 4) continue;

                    const bCount = this.getStackSize(b);
                    const total = aCount + bCount;

                    if (total <= Config.MobStacking.maxStack) {
                        this.setStackSize(a, total);
                        this.setPersistent(a); // Prevent despawn

                        // Visual effect
                        try {
                            a.dimension.spawnParticle("minecraft:villager_happy", b.location);
                            b.remove();
                        } catch (e) { }
                    }
                }
            }
        }
    }

    static setPersistent(entity) {
        // Trigger generic persistence event if available to prevent despawning
        try {
            entity.triggerEvent("minecraft:become_persistent");
        } catch (e) { }
    }

    static isExcluded(entity) {
        return Config.MobStacking.excludeTypes.includes(entity.typeId);
    }

    static getStackSize(entity) {
        try {
            const val = entity.getDynamicProperty(STACK_PROP);
            return typeof val === 'number' ? val : 1;
        } catch (e) {
            return 1;
        }
    }

    static setStackSize(entity, count) {
        try {
            entity.setDynamicProperty(STACK_PROP, count);
            if (count > 1) {
                entity.nameTag = `§6${this.cleanName(entity.typeId)} §fx${count}`;
            } else {
                entity.nameTag = "";
            }
        } catch (e) { }
    }

    static cleanName(typeId) {
        const name = typeId.replace("minecraft:", "");
        return name.charAt(0).toUpperCase() + name.slice(1);
    }

    static distance(loc1, loc2) {
        return Math.sqrt(Math.pow(loc1.x - loc2.x, 2) + Math.pow(loc1.y - loc2.y, 2) + Math.pow(loc1.z - loc2.z, 2));
    }

    static onEntityDie(event) {
        const { deadEntity } = event;
        let count = 1;
        // Try reading property directly
        try {
            const val = deadEntity.getDynamicProperty(STACK_PROP);
            if (typeof val === 'number') count = val;
        } catch (e) {
            return;
        }

        if (count <= 1) return;

        if (Config.MobStacking.mode === "ONE_HIT_KILL") return;

        const remaining = count - 1;

        try {
            const dim = deadEntity.dimension;
            const loc = deadEntity.location;
            const type = deadEntity.typeId;

            system.run(() => {
                const newEntity = dim.spawnEntity(type, loc);
                this.setStackSize(newEntity, remaining);
                this.setPersistent(newEntity); // Ensure new split entity is also persistent
            });
        } catch (e) {
            console.warn("Failed to unstack: " + e);
        }
    }
}
