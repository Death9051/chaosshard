package ru.death.chaosshard.quest.client;

import betterquesting.api.api.ApiReference;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.storage.DBEntry;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashSet;
import java.util.Set;

/** Отдельный класс, чтобы без Better Questing классы его API не грузились. */
@SideOnly(Side.CLIENT)
final class BqTaskAdvancements {

    static Set<ResourceLocation> collect() {
        Set<ResourceLocation> out = new HashSet<>();
        for (DBEntry<IQuest> q : QuestingAPI.getAPI(ApiReference.QUEST_DB).getEntries()) {
            for (DBEntry<ITask> t : q.getValue().getTasks().getEntries()) {
                ITask task = t.getValue();
                if (!"advancement".equals(task.getFactoryID().getPath())) {
                    continue;
                }
                String id = task.writeToNBT(new NBTTagCompound()).getString("advancement_id");
                if (!id.isEmpty()) {
                    out.add(new ResourceLocation(id));
                }
            }
        }
        return out;
    }

    private BqTaskAdvancements() {
    }
}
