package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.logic.StarColor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Verwandlungen, die das ME-Netz bestellt hat. Die Ringe erledigen sie im selben Tempo wie alles andere. */
public final class Orders {
    private static final int MOST = 4096;

    private static final class Job {
        final StarColor color;
        final ItemStack input;
        final Weaving.Result result;
        int times;

        Job(StarColor color, ItemStack input, Weaving.Result result, int times) {
            this.color = color;
            this.input = input.copyWithCount(1);
            this.result = result;
            this.times = times;
        }
    }

    private final List<Job> jobs = new ArrayList<>();
    private final List<ItemStack> done = new ArrayList<>();

    public boolean isEmpty() {
        return jobs.isEmpty() && done.isEmpty();
    }

    public boolean busy() {
        return done.size() > 16 || jobs.stream().mapToInt(job -> job.times).sum() >= MOST;
    }

    public boolean has(StarColor color) {
        return jobs.stream().anyMatch(job -> job.color == color);
    }

    public void add(StarColor color, ItemStack input, Weaving.Result result) {
        for (Job job : jobs) {
            if (job.color == color && ItemStack.isSameItemSameComponents(job.input, input) && ItemStack.isSameItemSameComponents(job.result.stack(), result.stack())) {
                job.times++;
                return;
            }
        }
        jobs.add(new Job(color, input, result, 1));
    }

    /** @return übrige Arbeitsschritte */
    public double work(StarColor color, double steps) {
        for (Job job : List.copyOf(jobs)) {
            if (job.color != color) {
                continue;
            }
            int times = Math.min(job.times, (int) (steps / job.result.effort()));
            if (times > 0) {
                steps -= times * job.result.effort();
                job.times -= times;
                finish(job.result.stack(), times * job.result.stack().getCount());
            }
            if (job.times > 0) {
                return steps;
            }
            jobs.remove(job);
        }
        return steps;
    }

    private void finish(ItemStack stack, int count) {
        for (ItemStack there : done) {
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                there.grow(count);
                return;
            }
        }
        done.add(stack.copyWithCount(count));
    }

    /** Gibt die Zutaten zurück, wenn es keinen Ring in dieser Farbe mehr gibt. */
    public void dropWithout(List<StarColor> rings) {
        for (Job job : List.copyOf(jobs)) {
            if (!rings.contains(job.color)) {
                finish(job.input, job.times * job.result.count());
                jobs.remove(job);
            }
        }
    }

    /** @return true wenn etwas ins Netz gewandert ist */
    public boolean deliver(@Nullable Net net) {
        Net.Items items = net == null || done.isEmpty() ? null : net.items();
        if (items == null) {
            return false;
        }
        done.forEach(stack -> stack.setCount(items.put(stack, false)));
        done.removeIf(ItemStack::isEmpty);
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag jobTags = new ListTag();
        for (Job job : jobs) {
            CompoundTag entry = new CompoundTag();
            entry.putByte("color", (byte) job.color.ordinal());
            entry.put("input", job.input.save(registries));
            entry.put("result", job.result.stack().save(registries));
            entry.putInt("count", job.result.count());
            entry.putInt("effort", job.result.effort());
            entry.putInt("times", job.times);
            jobTags.add(entry);
        }
        tag.put("jobs", jobTags);
        ListTag doneTags = new ListTag();
        for (ItemStack stack : done) {
            CompoundTag entry = new CompoundTag();
            entry.put("stack", stack.copyWithCount(1).save(registries));
            entry.putInt("count", stack.getCount());
            doneTags.add(entry);
        }
        tag.put("done", doneTags);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        jobs.clear();
        done.clear();
        for (Tag each : tag.getList("jobs", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) each;
            ItemStack input = ItemStack.parseOptional(registries, entry.getCompound("input"));
            ItemStack result = ItemStack.parseOptional(registries, entry.getCompound("result"));
            if (!input.isEmpty() && !result.isEmpty()) {
                jobs.add(new Job(StarColor.byIndex(entry.getByte("color")), input,
                        new Weaving.Result(entry.getInt("count"), result, Math.max(1, entry.getInt("effort"))), entry.getInt("times")));
            }
        }
        for (Tag each : tag.getList("done", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, ((CompoundTag) each).getCompound("stack"));
            if (!stack.isEmpty()) {
                stack.setCount(((CompoundTag) each).getInt("count"));
                done.add(stack);
            }
        }
    }
}
